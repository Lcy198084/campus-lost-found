package com.lostfound.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public final class MessageDtos {

    private MessageDtos() {
    }

    public record OpenRequest(@NotNull(message = "不能为空") Long targetUserId) {
    }

    public record SendRequest(@NotBlank(message = "不能为空") String content) {
    }

    public record ConversationView(
            Long id,
            Long targetUserId,
            String targetName,
            String lastMessage,
            LocalDateTime lastMessageAt,
            long unreadCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record MessageView(
            Long id,
            Long conversationId,
            Long senderId,
            String content,
            boolean isRead,
            LocalDateTime createdAt) {
    }

    public record MessagePage(List<MessageView> list, boolean hasMore) {
    }

    public record UnreadCount(long count) {
    }
}
