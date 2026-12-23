package com.lostfound.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class LostItemDtos {

    private LostItemDtos() {
    }

    public record SaveRequest(
            @NotBlank(message = "不能为空")
            @Size(max = 100, message = "长度不能超过100")
            String title,
            Long categoryId,
            @Size(max = 30, message = "长度不能超过30")
            String color,
            @Size(max = 50, message = "长度不能超过50")
            String brand,
            @Size(max = 100, message = "长度不能超过100")
            String location,
            LocalDateTime foundTime,
            @Size(max = 1000, message = "长度不能超过1000")
            String description,
            @Size(max = 255, message = "长度不能超过255")
            String imageUrl) {
    }

    public record StatusRequest(@NotBlank(message = "不能为空") String status) {
    }

    public record LostItemView(
            Long id,
            Long publisherId,
            String publisherName,
            String title,
            Long categoryId,
            String categoryName,
            String color,
            String brand,
            String location,
            LocalDateTime foundTime,
            String description,
            String imageUrl,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }
}
