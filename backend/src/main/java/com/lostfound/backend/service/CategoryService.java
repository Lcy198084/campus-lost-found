package com.lostfound.backend.service;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.dto.CategoryDtos.CategoryView;
import com.lostfound.backend.entity.Category;
import com.lostfound.backend.repository.CategoryRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryView> list() {
        return categoryRepository.findAllByOrderBySortAscIdAsc().stream().map(CategoryView::from).toList();
    }

    public Map<Long, String> namesOf(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return categoryRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
    }

    public void validateExists(Long categoryId) {
        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw BusinessException.badRequest("物品类别不存在");
        }
    }
}
