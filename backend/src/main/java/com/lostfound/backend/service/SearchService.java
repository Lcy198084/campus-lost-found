package com.lostfound.backend.service;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.AiClient.AiCandidate;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.config.AppProperties;
import com.lostfound.backend.dto.LostItemDtos.LostItemView;
import com.lostfound.backend.dto.SearchDtos.SearchHit;
import com.lostfound.backend.dto.SearchDtos.SearchResult;
import com.lostfound.backend.dto.SeekPostDtos.SeekPostView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 统一语义搜索：失物与寻物都走 AI 语义匹配，AI 不可用时降级到关键词查询。
 */
@Service
public class SearchService {

    private static final int MAX_SIZE = 50;

    private final AiClient aiClient;
    private final LostItemService lostItemService;
    private final SeekPostService seekPostService;
    private final AppProperties properties;

    public SearchService(AiClient aiClient, LostItemService lostItemService, SeekPostService seekPostService,
                         AppProperties properties) {
        this.aiClient = aiClient;
        this.lostItemService = lostItemService;
        this.seekPostService = seekPostService;
        this.properties = properties;
    }

    public SearchResult<LostItemView> searchLost(String query, Long categoryId, String status, int size) {
        String q = requireQuery(query);
        int limit = clampSize(size);
        String normalizedStatus = StringUtils.hasText(status) ? status.trim().toUpperCase() : null;

        Map<String, Object> filters = new HashMap<>();
        if (categoryId != null) {
            filters.put("category_id", categoryId);
        }
        if (normalizedStatus != null) {
            filters.put("status", normalizedStatus);
        }

        Optional<List<AiCandidate>> result = aiClient.match(q, filters, limit);
        if (result.isEmpty()) {
            PageResult<LostItemView> fallback = lostItemService.list(normalizedStatus, categoryId, q, 1, limit);
            return new SearchResult<>(fallback.list().stream()
                    .map(view -> new SearchHit<>(view, null, null, null, null, null)).toList(),
                    fallback.total(), true);
        }

        Map<Long, AiCandidate> byId = new LinkedHashMap<>();
        for (AiCandidate candidate : result.get()) {
            if (candidate.itemId() != null) {
                byId.putIfAbsent(candidate.itemId(), candidate);
            }
        }
        List<Long> ids = byId.keySet().stream().limit(limit).toList();
        Map<Long, LostItemView> views = new LinkedHashMap<>();
        for (LostItemView view : lostItemService.viewsInOrder(ids)) {
            views.put(view.id(), view);
        }
        List<SearchHit<LostItemView>> hits = new ArrayList<>();
        double minScore = properties.getMatch().getMinScore();
        for (Long id : ids) {
            LostItemView view = views.get(id);
            AiCandidate candidate = byId.get(id);
            if (view == null || candidate == null) {
                continue;
            }
            if (candidate.score() != null && candidate.score() < minScore) {
                continue;
            }
            if (categoryId != null && !categoryId.equals(view.categoryId())) {
                continue;
            }
            if (normalizedStatus != null && !normalizedStatus.equals(view.status())) {
                continue;
            }
            hits.add(hit(candidate, view));
            if (hits.size() >= limit) {
                break;
            }
        }
        return new SearchResult<>(hits, hits.size(), false);
    }

    public SearchResult<SeekPostView> searchSeeks(String query, String status, int size) {
        String q = requireQuery(query);
        int limit = clampSize(size);
        String normalizedStatus = StringUtils.hasText(status) ? status.trim().toUpperCase() : null;
        Map<String, Object> filters = new HashMap<>();
        if (normalizedStatus != null) {
            filters.put("status", normalizedStatus);
        }

        Optional<List<AiCandidate>> result = aiClient.matchSeeks(q, filters, limit);
        if (result.isEmpty()) {
            PageResult<SeekPostView> fallback = seekPostService.list(normalizedStatus, q, 1, limit);
            return new SearchResult<>(fallback.list().stream()
                    .map(view -> new SearchHit<>(view, null, null, null, null, null)).toList(),
                    fallback.total(), true);
        }

        Map<Long, AiCandidate> byId = new LinkedHashMap<>();
        for (AiCandidate candidate : result.get()) {
            if (candidate.itemId() != null) {
                byId.putIfAbsent(candidate.itemId(), candidate);
            }
        }
        List<Long> ids = byId.keySet().stream().limit(limit).toList();
        Map<Long, SeekPostView> views = new LinkedHashMap<>();
        for (SeekPostView view : seekPostService.viewsInOrder(ids)) {
            views.put(view.id(), view);
        }
        List<SearchHit<SeekPostView>> hits = new ArrayList<>();
        double minScore = properties.getMatch().getMinScore();
        for (Long id : ids) {
            SeekPostView view = views.get(id);
            AiCandidate candidate = byId.get(id);
            if (view == null || candidate == null) {
                continue;
            }
            if (candidate.score() != null && candidate.score() < minScore) {
                continue;
            }
            if (normalizedStatus != null && !normalizedStatus.equals(view.status())) {
                continue;
            }
            hits.add(hit(candidate, view));
            if (hits.size() >= limit) {
                break;
            }
        }
        return new SearchResult<>(hits, hits.size(), false);
    }

    private static <T> SearchHit<T> hit(AiCandidate candidate, T item) {
        return new SearchHit<>(item, candidate.score(), candidate.reason(), candidate.source(),
                candidate.semanticScore(), candidate.keywordScore());
    }

    private static String requireQuery(String query) {
        if (!StringUtils.hasText(query)) {
            throw BusinessException.badRequest("请输入搜索内容");
        }
        String q = query.trim();
        if (q.length() > 200) {
            throw BusinessException.badRequest("搜索内容不能超过 200 字");
        }
        return q;
    }

    private static int clampSize(int size) {
        if (size <= 0) {
            return 20;
        }
        return Math.min(size, MAX_SIZE);
    }
}
