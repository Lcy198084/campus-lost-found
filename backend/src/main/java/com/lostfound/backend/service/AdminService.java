package com.lostfound.backend.service;

import com.lostfound.backend.ai.MatchTaskPublisher;
import com.lostfound.backend.ai.MatchTaskWorker;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Pages;
import com.lostfound.backend.dto.AuthDtos.UserView;
import com.lostfound.backend.entity.Category;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.ClaimRepository;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.NotificationRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 管理员后台：数据概览统计、用户管理、死信队列管理。
 */
@Service
public class AdminService {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    private final SysUserRepository userRepository;
    private final LostItemRepository lostItemRepository;
    private final SeekPostRepository seekPostRepository;
    private final ClaimRepository claimRepository;
    private final MatchRecordRepository matchRecordRepository;
    private final NotificationRepository notificationRepository;
    private final CategoryService categoryService;
    private final StringRedisTemplate redisTemplate;

    public AdminService(SysUserRepository userRepository, LostItemRepository lostItemRepository,
                        SeekPostRepository seekPostRepository, ClaimRepository claimRepository,
                        MatchRecordRepository matchRecordRepository, NotificationRepository notificationRepository,
                        CategoryService categoryService, StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.lostItemRepository = lostItemRepository;
        this.seekPostRepository = seekPostRepository;
        this.claimRepository = claimRepository;
        this.matchRecordRepository = matchRecordRepository;
        this.notificationRepository = notificationRepository;
        this.categoryService = categoryService;
        this.redisTemplate = redisTemplate;
    }

    public Map<String, Object> feedbackSummary() {
        UserContext.requireAdmin();
        long useful = matchRecordRepository.countByFeedback("USEFUL");
        long notUseful = matchRecordRepository.countByFeedback("NOT_USEFUL");
        long total = useful + notUseful;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("useful", useful);
        result.put("notUseful", notUseful);
        result.put("total", total);
        result.put("usefulRate", total == 0 ? 0.0 : Math.round(useful * 1000.0 / total) / 10.0);
        return result;
    }

    public Map<String, Object> overview() {
        UserContext.requireAdmin();
        Map<String, Object> data = new LinkedHashMap<>();

        Map<String, Long> lostStatus = new LinkedHashMap<>();
        for (String status : List.of("OPEN", "CLAIMING", "CLAIMED", "CLOSED")) {
            lostStatus.put(status, lostItemRepository.countByStatus(status));
        }
        Map<String, Long> seekStatus = new LinkedHashMap<>();
        for (String status : List.of("SEARCHING", "FOUND", "CLOSED")) {
            seekStatus.put(status, seekPostRepository.countByStatus(status));
        }
        Map<String, Long> claimStatus = new LinkedHashMap<>();
        for (String status : List.of("PENDING", "APPROVED", "REJECTED")) {
            claimStatus.put(status, claimRepository.countByStatus(status));
        }

        long lostTotal = lostItemRepository.count();
        long claimed = lostStatus.getOrDefault("CLAIMED", 0L);

        data.put("users", userRepository.count());
        data.put("lostItems", lostTotal);
        data.put("seekPosts", seekPostRepository.count());
        data.put("claims", claimRepository.count());
        data.put("matches", matchRecordRepository.count());
        data.put("notifications", notificationRepository.count());
        data.put("lostStatus", lostStatus);
        data.put("seekStatus", seekStatus);
        data.put("claimStatus", claimStatus);
        data.put("foundRate", lostTotal == 0 ? 0.0 : Math.round(claimed * 1000.0 / lostTotal) / 10.0);
        data.put("avgMatchScore", Math.round(matchRecordRepository.averageScore() * 10) / 10.0);
        data.put("highMatchCount", matchRecordRepository.countHighScore());
        long feedbackUseful = matchRecordRepository.countByFeedback("USEFUL");
        long feedbackNotUseful = matchRecordRepository.countByFeedback("NOT_USEFUL");
        long feedbackTotal = feedbackUseful + feedbackNotUseful;
        data.put("feedbackUseful", feedbackUseful);
        data.put("feedbackNotUseful", feedbackNotUseful);
        data.put("feedbackTotal", feedbackTotal);
        data.put("feedbackUsefulRate", feedbackTotal == 0 ? 0.0 : Math.round(feedbackUseful * 1000.0 / feedbackTotal) / 10.0);

        Map<Long, String> categoryNames = categoryService.list().stream()
                .collect(Collectors.toMap(c -> c.id(), c -> c.name()));
        List<Map<String, Object>> categoryDist = new ArrayList<>();
        for (Object[] row : lostItemRepository.countByCategory()) {
            Object rawId = row[0];
            String name = rawId == null ? "未分类" : categoryNames.getOrDefault(((Number) rawId).longValue(), "未分类");
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("name", name);
            cell.put("count", ((Number) row[1]).longValue());
            categoryDist.add(cell);
        }
        categoryDist.sort((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")));
        data.put("categoryDist", categoryDist);
        data.put("lostTrend", buildTrend(lostItemRepository.dailyTrend()));
        data.put("seekTrend", buildTrend(seekPostRepository.dailyTrend()));

        Long deadCount = redisTemplate.opsForList().size(MatchTaskWorker.DEAD_LETTER_KEY);
        data.put("deadLetterCount", deadCount == null ? 0L : deadCount);
        return data;
    }

    private List<Map<String, Object>> buildTrend(List<Object[]> rows) {
        Map<String, Long> byDay = new LinkedHashMap<>();
        for (Object[] row : rows) {
            byDay.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            String day = today.minusDays(i).format(DAY_FORMAT);
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("date", day);
            cell.put("count", byDay.getOrDefault(day, 0L));
            trend.add(cell);
        }
        return trend;
    }

    public PageResult<UserView> listUsers(String keyword, int page, int size) {
        UserContext.requireAdmin();
        Pageable pageable = Pages.ofLatest(page, size);
        Page<SysUser> result;
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            result = userRepository.findByUsernameContainingIgnoreCaseOrNicknameContainingIgnoreCase(kw, kw, pageable);
        } else {
            result = userRepository.findAll(pageable);
        }
        return PageResult.of(result, result.getContent().stream().map(UserView::from).toList());
    }

    public UserView updateUserRole(Long id, String role) {
        LoginUser admin = UserContext.requireAdmin();
        String target = role == null ? "" : role.trim().toUpperCase();
        if (!List.of("USER", "ADMIN").contains(target)) {
            throw BusinessException.badRequest("角色不合法");
        }
        if (admin.id().equals(id)) {
            throw BusinessException.badRequest("不能修改自己的角色");
        }
        SysUser user = userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("用户不存在"));
        user.setRole(target);
        return UserView.from(userRepository.save(user));
    }

    public Map<String, Object> deadLetters(int limit) {
        UserContext.requireAdmin();
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        Long size = redisTemplate.opsForList().size(MatchTaskWorker.DEAD_LETTER_KEY);
        List<String> items = redisTemplate.opsForList()
                .range(MatchTaskWorker.DEAD_LETTER_KEY, 0, safeLimit - 1);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", size == null ? 0L : size);
        data.put("items", items == null ? List.of() : items);
        return data;
    }

    public int requeueDeadLetters() {
        UserContext.requireAdmin();
        int requeued = 0;
        for (int i = 0; i < 200; i++) {
            String task = redisTemplate.opsForList().leftPop(MatchTaskWorker.DEAD_LETTER_KEY);
            if (task == null) {
                break;
            }
            // 重置重试次数，例如 seek:12:2 重新入队为 seek:12
            String[] parts = task.split(":");
            String base = parts.length >= 2 ? parts[0] + ":" + parts[1] : task;
            redisTemplate.opsForList().rightPush(MatchTaskPublisher.QUEUE_KEY, base);
            requeued++;
        }
        return requeued;
    }
}
