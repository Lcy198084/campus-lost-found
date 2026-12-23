package com.lostfound.backend.ai;

import com.lostfound.backend.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 匹配任务消费者：定时从 Redis 队列取任务，每次最多处理 5 个。
 * 任务格式：seek:&lt;seekPostId&gt; 或 seek:&lt;seekPostId&gt;:&lt;重试次数&gt;。
 * 处理失败时最多重试 2 次，重试耗尽写入死信队列 lostfound:match:dead。
 */
@Component
public class MatchTaskWorker {

    public static final String DEAD_LETTER_KEY = "lostfound:match:dead";
    private static final Logger log = LoggerFactory.getLogger(MatchTaskWorker.class);
    private static final int BATCH_SIZE = 5;
    private static final int MAX_RETRY = 2;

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
                handleFailure(task, e);
            }
        }
    }

    private void handleFailure(String task, Exception e) {
        int attempt = parseAttempt(task);
        if (attempt < MAX_RETRY) {
            try {
                redisTemplate.opsForList().rightPush(MatchTaskPublisher.QUEUE_KEY, baseTask(task) + ":" + (attempt + 1));
                log.warn("处理匹配任务失败，准备第 {} 次重试 task={} err={}", attempt + 1, task, e.getMessage());
            } catch (Exception re) {
                log.error("匹配任务重新入队失败 task={} err={}", task, re.getMessage());
            }
            return;
        }
        try {
            redisTemplate.opsForList().rightPush(DEAD_LETTER_KEY, task);
            log.error("匹配任务重试耗尽，已进入死信队列 task={} err={}", task, e.getMessage());
        } catch (Exception de) {
            log.error("写入死信队列失败 task={} err={}", task, de.getMessage());
        }
    }

    private static String baseTask(String task) {
        String[] parts = task.split(":");
        return parts.length >= 2 ? parts[0] + ":" + parts[1] : task;
    }

    private static int parseAttempt(String task) {
        String[] parts = task.split(":");
        if (parts.length >= 3) {
            try {
                return Integer.parseInt(parts[2]);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
