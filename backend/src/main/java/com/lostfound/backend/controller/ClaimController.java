package com.lostfound.backend.controller;

import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.ClaimDtos.ClaimView;
import com.lostfound.backend.dto.ClaimDtos.CreateRequest;
import com.lostfound.backend.dto.ClaimDtos.StatusRequest;
import com.lostfound.backend.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    public Result<ClaimView> create(@Valid @RequestBody CreateRequest request) {
        return Result.ok(claimService.create(request));
    }

    @GetMapping("/mine")
    public Result<PageResult<ClaimView>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(claimService.mine(page, size));
    }

    @GetMapping("/received")
    public Result<PageResult<ClaimView>> received(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(claimService.received(page, size));
    }

    @PatchMapping("/{id}/status")
    public Result<ClaimView> handle(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return Result.ok(claimService.handle(id, request.status()));
    }
}
