package com.lostfound.backend.dto;

import com.lostfound.backend.entity.Category;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CategoryView(Long id, String name, Integer sort) {

        public static CategoryView from(Category category) {
            return new CategoryView(category.getId(), category.getName(), category.getSort());
        }
    }
}
