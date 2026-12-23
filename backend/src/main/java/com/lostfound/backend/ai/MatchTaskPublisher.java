package com.lostfound.backend.ai;

import com.lostfound.backend.config.AppProperties;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.repository.SeekPostRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 匹配任务生产者：把寻物帖 id 写入 Redis 队列，由 MatchTaskWorker 异步消费。
 */
@Component
public class MatchTaskPublisher {

    public static final String QUEUE_KEY = "lostfound:match:queue";
    private static final Logger log = LoggerFactory.getLogger(MatchTaskPublisher.class);

    private final StringRedisTemplate redisTemplate;
    private final SeekPostRepository seekPostRepository;
    private final AppProperties properties;

    public MatchTaskPublisher(StringRedisTemplate redisTemplate, SeekPostRepository seekPostRepository,
                              AppProperties properties) {
        this.redisTemplate = redisTemplate;
        this.seekPostRepository = seekPostRepository;
        this.properties = properties;
    }

    public void enqueueSeek(Long seekPostId) {
        try {
            redisTemplate.opsForList().rightPush(QUEUE_KEY, "seek:" + seekPostId);
        } catch (Exception e) {
            log.warn("匹配任务入队失败，已跳过 seekPostId={} err={}", seekPostId, e.getMessage());
        }
    }

    /**
     * 新增或恢复失物后，让所有寻找中的寻物帖重新匹配。
     */
    public void enqueueAllSearching() {
        try {
            int limit = properties.getMatch().getRematchLimit();
            List<SeekPost> posts = seekPostRepository.findByStatusOrderByCreatedAtDesc("SEARCHING",
                    PageRequest.of(0, Math.max(limit, 1)));
            for (SeekPost post : posts) {
                enqueueSeek(post.getId());
            }
            if (!posts.isEmpty()) {
                log.info("已入队 {} 个寻物帖重匹配任务", posts.size());
            }
        } catch (Exception e) {
            log.warn("批量入队匹配任务失败，已跳过 err={}", e.getMessage());
        }
    }
}
