package com.lostfound.backend.controller;

import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.SeekPostDtos.MatchView;
import com.lostfound.backend.dto.SeekPostDtos.SaveRequest;
import com.lostfound.backend.dto.SeekPostDtos.SeekPostView;
import com.lostfound.backend.dto.SeekPostDtos.StatusRequest;
import com.lostfound.backend.dto.SeekPostDtos.FeedbackRequest;
import com.lostfound.backend.service.SeekPostService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/seek-posts")
public class SeekPostController {

    private final SeekPostService seekPostService;

    public SeekPostController(SeekPostService seekPostService) {
        this.seekPostService = seekPostService;
    }

    @PostMapping
    public Result<SeekPostView> create(@Valid @RequestBody SaveRequest request) {
        return Result.ok(seekPostService.create(request));
    }

    @GetMapping
    public Result<PageResult<SeekPostView>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(seekPostService.list(status, keyword, page, size));
    }

    @GetMapping("/mine")
    public Result<PageResult<SeekPostView>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(seekPostService.mine(page, size));
    }

    @GetMapping("/{id}")
    public Result<SeekPostView> detail(@PathVariable Long id) {
        return Result.ok(seekPostService.detail(id));
    }

    @PutMapping("/{id}")
    public Result<SeekPostView> update(@PathVariable Long id, @Valid @RequestBody SaveRequest request) {
        return Result.ok(seekPostService.update(id, request));
    }

    @GetMapping("/{id}/matches")
    public Result<List<MatchView>> matches(@PathVariable Long id) {
        return Result.ok(seekPostService.matches(id));
    }

    @PostMapping("/{id}/matches/{matchId}/feedback")
    public Result<MatchView> feedback(@PathVariable Long id, @PathVariable Long matchId,
                                      @Valid @RequestBody FeedbackRequest request) {
        return Result.ok(seekPostService.feedback(id, matchId, request.feedback()));
    }

    @PostMapping("/{id}/rematch")
    public Result<Void> rematch(@PathVariable Long id) {
        seekPostService.rematch(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    public Result<SeekPostView> changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return Result.ok(seekPostService.changeStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        seekPostService.delete(id);
        return Result.ok();
    }
}
