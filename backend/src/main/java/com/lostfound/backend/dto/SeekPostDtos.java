package com.lostfound.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class SeekPostDtos {

    private SeekPostDtos() {
    }

    public record SaveRequest(
            @NotBlank(message = "不能为空")
            @Size(max = 100, message = "长度不能超过100")
            String title,
            @NotBlank(message = "不能为空")
            @Size(max = 1000, message = "长度不能超过1000")
            String description,
            @Size(max = 255, message = "长度不能超过255")
            String imageUrl,
            @Size(max = 100, message = "长度不能超过100")
            String locationHint,
            LocalDateTime lostTime) {
    }

    public record StatusRequest(@NotBlank(message = "不能为空") String status) {
    }

    public record FeedbackRequest(@NotBlank(message = "不能为空") String feedback) {
    }

    public record SeekPostView(
            Long id,
            Long userId,
            String userName,
            String title,
            String description,
            String imageUrl,
            String locationHint,
            LocalDateTime lostTime,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record MatchView(
            Long id,
            Long seekPostId,
            Long lostItemId,
            String itemTitle,
            String itemLocation,
            String itemStatus,
            BigDecimal score,
            String reason,
            String source,
            String feedback,
            LocalDateTime createdAt) {
    }
}
