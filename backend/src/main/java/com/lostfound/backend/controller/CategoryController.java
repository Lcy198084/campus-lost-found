package com.lostfound.backend.controller;

import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.CategoryDtos.CategoryView;
import com.lostfound.backend.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public Result<List<CategoryView>> list() {
        return Result.ok(categoryService.list());
    }
}
