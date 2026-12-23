package com.lostfound.backend.common;

import java.util.List;
import org.springframework.data.domain.Page;

public record PageResult<T>(List<T> list, long total, int page, int size) {

    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    public static <T, R> PageResult<R> of(Page<T> page, List<R> list) {
        return new PageResult<>(list, page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }
}
