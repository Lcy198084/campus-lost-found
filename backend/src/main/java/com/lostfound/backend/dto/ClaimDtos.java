package com.lostfound.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ClaimDtos {

    private ClaimDtos() {
    }

    public record CreateRequest(
            @NotNull(message = "不能为空") Long lostItemId,
            Long seekPostId,
            @NotBlank(message = "不能为空")
            @Size(max = 500, message = "长度不能超过500")
            String proof) {
    }

    public record StatusRequest(@NotBlank(message = "不能为空") String status) {
    }

    public record ClaimView(
            Long id,
            Long lostItemId,
            String lostItemTitle,
            Long seekPostId,
            Long applicantId,
            String applicantName,
            String proof,
            String status,
            LocalDateTime createdAt,
            LocalDateTime handledAt) {
    }
}
