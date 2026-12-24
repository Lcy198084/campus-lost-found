package com.lostfound.backend.service;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.MatchTaskPublisher;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Pages;
import com.lostfound.backend.common.SearchKeywords;
import com.lostfound.backend.dto.SeekPostDtos.MatchView;
import com.lostfound.backend.dto.SeekPostDtos.SaveRequest;
import com.lostfound.backend.dto.SeekPostDtos.SeekPostView;
import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.entity.MatchRecord;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.repository.SysUserRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SeekPostService {

    public static final Set<String> STATUSES = Set.of("SEARCHING", "FOUND", "CLOSED");

    private final SeekPostRepository seekPostRepository;
    private final SysUserRepository userRepository;
    private final LostItemRepository lostItemRepository;
    private final MatchRecordRepository matchRecordRepository;
    private final MatchTaskPublisher matchTaskPublisher;
    private final AiClient aiClient;

    public SeekPostService(SeekPostRepository seekPostRepository, SysUserRepository userRepository,
                           LostItemRepository lostItemRepository, MatchRecordRepository matchRecordRepository,
                           MatchTaskPublisher matchTaskPublisher, AiClient aiClient) {
        this.seekPostRepository = seekPostRepository;
        this.userRepository = userRepository;
        this.lostItemRepository = lostItemRepository;
        this.matchRecordRepository = matchRecordRepository;
        this.matchTaskPublisher = matchTaskPublisher;
        this.aiClient = aiClient;
    }

    @Transactional
    public SeekPostView create(SaveRequest request) {
        SeekPost post = new SeekPost();
        post.setUserId(UserContext.require().id());
        post.setTitle(request.title().trim());
        post.setDescription(request.description().trim());
        post.setImageUrl(trimToNull(request.imageUrl()));
        post.setLocationHint(trimToNull(request.locationHint()));
        post.setLostTime(request.lostTime());
        post.setStatus("SEARCHING");
        SeekPost saved = seekPostRepository.save(post);
        aiClient.upsertSeeks(List.of(toIndexPayload(saved)));
        matchTaskPublisher.enqueueSeek(saved.getId());
        return toViews(List.of(saved)).get(0);
    }

    public PageResult<SeekPostView> list(String status, String keyword, int page, int size) {
        return query(status, keyword, null, page, size);
    }

    public PageResult<SeekPostView> mine(int page, int size) {
        return query(null, null, UserContext.require().id(), page, size);
    }

    public SeekPostView detail(Long id) {
        return toViews(List.of(getOrThrow(id))).get(0);
    }

    @Transactional
    public SeekPostView update(Long id, SaveRequest request) {
        SeekPost post = getOrThrow(id);
        checkOwner(post);
        post.setTitle(request.title().trim());
        post.setDescription(request.description().trim());
        post.setImageUrl(trimToNull(request.imageUrl()));
        post.setLocationHint(trimToNull(request.locationHint()));
        post.setLostTime(request.lostTime());
        SeekPost saved = seekPostRepository.save(post);
        aiClient.upsertSeeks(List.of(toIndexPayload(saved)));
        if ("SEARCHING".equals(saved.getStatus())) {
            matchTaskPublisher.enqueueSeek(saved.getId());
        }
        return toViews(List.of(saved)).get(0);
    }

    public List<MatchView> matches(Long id) {
        getOrThrow(id);
        List<MatchRecord> records = matchRecordRepository.findBySeekPostIdOrderByScoreDesc(id);
        if (records.isEmpty()) {
            return List.of();
        }
        Set<Long> itemIds = records.stream().map(MatchRecord::getLostItemId).collect(Collectors.toSet());
        Map<Long, LostItem> items = lostItemRepository.findAllById(itemIds).stream()
                .collect(Collectors.toMap(LostItem::getId, item -> item));
        return records.stream().map(record -> {
            LostItem item = items.get(record.getLostItemId());
            return new MatchView(
                    record.getId(),
                    record.getSeekPostId(),
                    record.getLostItemId(),
                    item == null ? "失物已删除" : item.getTitle(),
                    item == null ? null : item.getLocation(),
                    item == null ? null : item.getStatus(),
                    record.getScore(),
                    record.getReason(),
                    record.getSource(),
                    record.getFeedback(),
                    record.getCreatedAt());
        }).toList();
    }

    public void rematch(Long id) {
        SeekPost post = getOrThrow(id);
        checkOwner(post);
        if (!"SEARCHING".equals(post.getStatus())) {
            throw BusinessException.badRequest("只有寻找中的寻物帖可以重新匹配");
        }
        matchTaskPublisher.enqueueSeek(post.getId());
    }

    /**
     * 失主对匹配线索提交反馈，用于在线评估精排效果。
     */
    @Transactional
    public MatchView feedback(Long id, Long matchId, String rawFeedback) {
        SeekPost post = getOrThrow(id);
        checkOwner(post);
        String verdict = rawFeedback == null ? "" : rawFeedback.trim().toUpperCase();
        if (!Set.of("USEFUL", "NOT_USEFUL").contains(verdict)) {
            throw BusinessException.badRequest("反馈类型不合法");
        }
        MatchRecord record = matchRecordRepository.findById(matchId)
                .orElseThrow(() -> BusinessException.notFound("匹配记录不存在"));
        if (!record.getSeekPostId().equals(id)) {
            throw BusinessException.badRequest("匹配记录不属于该寻物帖");
        }
        record.setFeedback(verdict);
        record.setFeedbackAt(java.time.LocalDateTime.now());
        matchRecordRepository.save(record);
        return matches(id).stream()
                .filter(view -> view.id().equals(matchId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound("匹配记录不存在"));
    }

    @Transactional
    public SeekPostView changeStatus(Long id, String status) {
        String target = status == null ? "" : status.trim().toUpperCase();
        if (!STATUSES.contains(target)) {
            throw BusinessException.badRequest("寻物状态不合法");
        }
        SeekPost post = getOrThrow(id);
        checkOwner(post);
        post.setStatus(target);
        SeekPost saved = seekPostRepository.save(post);
        aiClient.upsertSeeks(List.of(toIndexPayload(saved)));
        if ("SEARCHING".equals(target)) {
            matchTaskPublisher.enqueueSeek(saved.getId());
        }
        return toViews(List.of(saved)).get(0);
    }

    @Transactional
    public void delete(Long id) {
        SeekPost post = getOrThrow(id);
        checkOwner(post);
        matchRecordRepository.deleteBySeekPostId(id);
        aiClient.deleteSeek(id);
        seekPostRepository.delete(post);
    }

    /**
     * 组装推送给 AI 服务的寻物索引数据。
     */
    public Map<String, Object> toIndexPayload(SeekPost post) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", post.getId());
        payload.put("title", post.getTitle());
        putIfPresent(payload, "description", post.getDescription());
        putIfPresent(payload, "location", post.getLocationHint());
        putIfPresent(payload, "status", post.getStatus());
        return payload;
    }

    /**
     * 按给定顺序返回寻物视图，供语义搜索结果回查数据库使用。
     */
    public List<SeekPostView> viewsInOrder(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<Long, SeekPost> found = seekPostRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(SeekPost::getId, post -> post));
        List<SeekPost> ordered = ids.stream().map(found::get).filter(Objects::nonNull).toList();
        return toViews(ordered);
    }

    private static void putIfPresent(Map<String, Object> map, String key, String value) {
        if (StringUtils.hasText(value)) {
            map.put(key, value);
        }
    }

    public SeekPost getOrThrow(Long id) {
        return seekPostRepository.findById(id).orElseThrow(() -> BusinessException.notFound("寻物帖不存在"));
    }

    private PageResult<SeekPostView> query(String status, String keyword, Long userId, int page, int size) {
        Specification<SeekPost> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (StringUtils.hasText(keyword)) {
                List<Predicate> termPredicates = new ArrayList<>();
                for (List<List<String>> alternatives : SearchKeywords.parse(keyword)) {
                    List<Predicate> orParts = new ArrayList<>();
                    for (List<String> parts : alternatives) {
                        List<Predicate> andParts = new ArrayList<>();
                        for (String part : parts) {
                            String like = "%" + part + "%";
                            andParts.add(cb.or(
                                    cb.like(root.get("title"), like),
                                    cb.like(root.get("description"), like),
                                    cb.like(root.get("locationHint"), like)));
                        }
                        orParts.add(cb.and(andParts.toArray(new Predicate[0])));
                    }
                    termPredicates.add(cb.or(orParts.toArray(new Predicate[0])));
                }
                if (!termPredicates.isEmpty()) {
                    predicates.add(cb.and(termPredicates.toArray(new Predicate[0])));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<SeekPost> result = seekPostRepository.findAll(spec, Pages.ofLatest(page, size));
        return PageResult.of(result, toViews(result.getContent()));
    }

    private List<SeekPostView> toViews(List<SeekPost> posts) {
        if (posts.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = posts.stream().map(SeekPost::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername()));
        return posts.stream().map(post -> new SeekPostView(
                post.getId(),
                post.getUserId(),
                userNames.get(post.getUserId()),
                post.getTitle(),
                post.getDescription(),
                post.getImageUrl(),
                post.getLocationHint(),
                post.getLostTime(),
                post.getStatus(),
                post.getCreatedAt(),
                post.getUpdatedAt())).toList();
    }

    private void checkOwner(SeekPost post) {
        LoginUser user = UserContext.require();
        if (!user.isAdmin() && !post.getUserId().equals(user.id())) {
            throw BusinessException.forbidden("无权操作该寻物帖");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
