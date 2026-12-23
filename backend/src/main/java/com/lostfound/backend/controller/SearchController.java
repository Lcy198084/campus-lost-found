package com.lostfound.backend.controller;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.service.SearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public Result<?> search(
            @RequestParam(defaultValue = "lost") String type,
            @RequestParam String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "20") int size) {
        String normalized = type == null ? "lost" : type.trim().toLowerCase();
        if ("lost".equals(normalized) || "lost-items".equals(normalized)) {
            return Result.ok(searchService.searchLost(query, categoryId, status, size));
        }
        if ("seek".equals(normalized) || "seeks".equals(normalized) || "seek-posts".equals(normalized)) {
            return Result.ok(searchService.searchSeeks(query, status, size));
        }
        throw BusinessException.badRequest("搜索类型不合法");
    }
}
