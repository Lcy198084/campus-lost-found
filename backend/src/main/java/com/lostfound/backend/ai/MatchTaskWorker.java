package com.lostfound.backend.ai;

import com.lostfound.backend.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 匹配任务消费者：定时从 Redis 队列取任务，每次最多处理 5 个。
 */
@Component
public class MatchTaskWorker {

    private static final Logger log = LoggerFactory.getLogger(MatchTaskWorker.class);
    private static final int BATCH_SIZE = 5;

    private final StringRedisTemplate redisTemplate;
    private final MatchService matchService;

    public MatchTaskWorker(StringRedisTemplate redisTemplate, MatchService matchService) {
        this.redisTemplate = redisTemplate;
        this.matchService = matchService;
    }

    @Scheduled(fixedDelay = 1500)
    public void poll() {
        for (int i = 0; i < BATCH_SIZE; i++) {
            String task;
            try {
                task = redisTemplate.opsForList().leftPop(MatchTaskPublisher.QUEUE_KEY);
            } catch (Exception e) {
                log.warn("读取匹配任务队列失败 err={}", e.getMessage());
                return;
            }
            if (task == null) {
                return;
            }
            try {
                matchService.processTask(task);
            } catch (Exception e) {
                log.warn("处理匹配任务失败 task={} err={}", task, e.getMessage());
            }
        }
    }
}
