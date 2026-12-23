package com.lostfound.backend.dto;

import java.util.List;

public final class SearchDtos {

    private SearchDtos() {
    }

    public record SearchHit<T>(
            T item,
            Double score,
            String reason,
            String source,
            Double semanticScore,
            Double keywordScore) {
    }

    public record SearchResult<T>(
            List<SearchHit<T>> list,
            long total,
            boolean fallback) {
    }
}
