package com.lostfound.backend.service;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.AiClient.AiCandidate;
import com.lostfound.backend.config.AppProperties;
import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.entity.MatchRecord;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 处理单条匹配任务：调用 AI 匹配，把结果写入 match_record，并为新出现的候选给失主发通知。
 */
@Service
public class MatchService {

    private static final Logger log = LoggerFactory.getLogger(MatchService.class);
    private static final Set<String> MATCHABLE_STATUSES = Set.of("OPEN", "CLAIMING");

    private final SeekPostRepository seekPostRepository;
    private final LostItemRepository lostItemRepository;
    private final MatchRecordRepository matchRecordRepository;
    private final AiClient aiClient;
    private final NotificationService notificationService;
    private final AppProperties properties;

    public MatchService(SeekPostRepository seekPostRepository, LostItemRepository lostItemRepository,
                        MatchRecordRepository matchRecordRepository, AiClient aiClient,
                        NotificationService notificationService, AppProperties properties) {
        this.seekPostRepository = seekPostRepository;
        this.lostItemRepository = lostItemRepository;
        this.matchRecordRepository = matchRecordRepository;
        this.aiClient = aiClient;
        this.notificationService = notificationService;
        this.properties = properties;
    }

    @Transactional
    public void processTask(String task) {
        if (task == null || !task.startsWith("seek:")) {
            return;
        }
        Long seekPostId;
        try {
            String[] parts = task.split(":");
            seekPostId = Long.parseLong(parts[1]);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            log.warn("忽略无法解析的匹配任务 task={}", task);
            return;
        }
        SeekPost post = seekPostRepository.findById(seekPostId).orElse(null);
        if (post == null || !"SEARCHING".equals(post.getStatus())) {
            return;
        }

        String query = (post.getTitle() + " " + post.getDescription()).trim();
        int topK = properties.getMatch().getTopK();
        Map<String, Object> filters = Map.of("statuses", List.of("OPEN", "CLAIMING"));
        Optional<List<AiCandidate>> result = aiClient.match(query, filters, topK);
        if (result.isEmpty()) {
            log.warn("AI 服务不可用，匹配任务跳过 seekPostId={}", seekPostId);
            return;
        }

        Map<Long, AiCandidate> fresh = new LinkedHashMap<>();
        for (AiCandidate candidate : result.get()) {
            if (candidate.itemId() == null || candidate.score() == null) {
                continue;
            }
            if (candidate.score() < properties.getMatch().getMinScore()) {
                continue;
            }
            fresh.putIfAbsent(candidate.itemId(), candidate);
        }

        Map<Long, LostItem> items = lostItemRepository.findAllById(fresh.keySet()).stream()
                .filter(item -> MATCHABLE_STATUSES.contains(item.getStatus()))
                .collect(Collectors.toMap(LostItem::getId, item -> item));
        fresh.keySet().retainAll(items.keySet());

        List<MatchRecord> existing = matchRecordRepository.findBySeekPostIdOrderByScoreDesc(seekPostId);
        Map<Long, MatchRecord> existingByItem = existing.stream()
                .collect(Collectors.toMap(MatchRecord::getLostItemId, record -> record, (a, b) -> a));

        List<MatchRecord> toSave = new ArrayList<>();
        List<AiCandidate> newCandidates = new ArrayList<>();
        for (AiCandidate candidate : fresh.values()) {
            MatchRecord record = existingByItem.get(candidate.itemId());
            boolean isNew = record == null;
            if (isNew) {
                record = new MatchRecord();
                record.setSeekPostId(seekPostId);
                record.setLostItemId(candidate.itemId());
            }
            record.setScore(BigDecimal.valueOf(candidate.score()).setScale(2, RoundingMode.HALF_UP));
            record.setReason(truncate(candidate.reason(), 500));
            record.setSource(truncate(candidate.source(), 30));
            toSave.add(record);
            if (isNew) {
                newCandidates.add(candidate);
            }
        }
        matchRecordRepository.saveAll(toSave);

        List<MatchRecord> stale = existing.stream()
                .filter(record -> !fresh.containsKey(record.getLostItemId()))
                .toList();
        if (!stale.isEmpty()) {
            matchRecordRepository.deleteAll(stale);
        }

        notifyNewMatches(post, items, newCandidates);
        log.info("匹配任务完成 seekPostId={} 候选={} 新增={} 移除={}", seekPostId, fresh.size(),
                newCandidates.size(), stale.size());
    }

    private void notifyNewMatches(SeekPost post, Map<Long, LostItem> items, List<AiCandidate> newCandidates) {
        int limit = properties.getMatch().getNotifyLimit();
        double notifyScore = properties.getMatch().getNotifyScore();
        List<AiCandidate> toNotify = newCandidates.stream()
                .filter(candidate -> candidate.score() >= notifyScore)
                .sorted(Comparator.comparing(AiCandidate::score).reversed())
                .limit(Math.max(limit, 0))
                .toList();
        for (AiCandidate candidate : toNotify) {
            LostItem item = items.get(candidate.itemId());
            if (item == null) {
                continue;
            }
            String content = "您发布的寻物《" + post.getTitle() + "》有一条新线索：失物《" + item.getTitle()
                    + "》，匹配度 " + BigDecimal.valueOf(candidate.score()).setScale(1, RoundingMode.HALF_UP);
            notificationService.create(post.getUserId(), "MATCH", "发现一条匹配线索", content, item.getId());
        }
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
