package com.lostfound.backend.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Pages {

    private Pages() {
    }

    /**
     * 页码从 1 开始，每页数量限制在 1 到 50 之间。
     */
    public static Pageable of(int page, int size, Sort sort) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return PageRequest.of(safePage - 1, safeSize, sort);
    }

    public static Pageable ofLatest(int page, int size) {
        return of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
