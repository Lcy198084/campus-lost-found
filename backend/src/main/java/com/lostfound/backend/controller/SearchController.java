package com.lostfound.backend.controller;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.service.SearchService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private static final Logger log = LoggerFactory.getLogger(SearchController.class);
    private static final int SEARCH_LIMIT_PER_MINUTE = 60;
    private static final String SEARCH_RATE_KEY_PREFIX = "lostfound:search:rate:";

    private final SearchService searchService;
    private final StringRedisTemplate redisTemplate;

    public SearchController(SearchService searchService, StringRedisTemplate redisTemplate) {
        this.searchService = searchService;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public Result<?> search(
            @RequestParam(defaultValue = "lost") String type,
            @RequestParam String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        checkSearchRateLimit(request);
        String normalized = type == null ? "lost" : type.trim().toLowerCase();
        if ("lost".equals(normalized) || "lost-items".equals(normalized)) {
            return Result.ok(searchService.searchLost(query, categoryId, status, size));
        }
        if ("seek".equals(normalized) || "seeks".equals(normalized) || "seek-posts".equals(normalized)) {
            return Result.ok(searchService.searchSeeks(query, status, size));
        }
        throw BusinessException.badRequest("搜索类型不合法");
    }

    private void checkSearchRateLimit(HttpServletRequest request) {
        try {
            String ip = request.getRemoteAddr();
            String key = SEARCH_RATE_KEY_PREFIX + ip;
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(1));
            }
            if (count != null && count > SEARCH_LIMIT_PER_MINUTE) {
                throw BusinessException.badRequest("搜索过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("搜索限流检查跳过 err={}", e.getMessage());
        }
    }
}
