package com.lostfound.backend.controller;

import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.LostItemDtos.LostItemView;
import com.lostfound.backend.dto.LostItemDtos.SaveRequest;
import com.lostfound.backend.dto.LostItemDtos.StatusRequest;
import com.lostfound.backend.service.LostItemService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lost-items")
public class LostItemController {

    private final LostItemService lostItemService;

    public LostItemController(LostItemService lostItemService) {
        this.lostItemService = lostItemService;
    }

    @PostMapping
    public Result<LostItemView> create(@Valid @RequestBody SaveRequest request) {
        return Result.ok(lostItemService.create(request));
    }

    @GetMapping
    public Result<PageResult<LostItemView>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(lostItemService.list(status, categoryId, keyword, page, size));
    }

    @GetMapping("/mine")
    public Result<PageResult<LostItemView>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(lostItemService.mine(page, size));
    }

    @GetMapping("/{id}")
    public Result<LostItemView> detail(@PathVariable Long id) {
        return Result.ok(lostItemService.detail(id));
    }

    @PutMapping("/{id}")
    public Result<LostItemView> update(@PathVariable Long id, @Valid @RequestBody SaveRequest request) {
        return Result.ok(lostItemService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public Result<LostItemView> changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return Result.ok(lostItemService.changeStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        lostItemService.delete(id);
        return Result.ok();
    }
}
