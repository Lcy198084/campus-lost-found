package com.lostfound.backend.dto;

import com.lostfound.backend.entity.Notification;
import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationView(
            Long id,
            String type,
            String title,
            String content,
            Long relatedId,
            Boolean isRead,
            LocalDateTime createdAt) {

        public static NotificationView from(Notification n) {
            return new NotificationView(n.getId(), n.getType(), n.getTitle(), n.getContent(),
                    n.getRelatedId(), n.getIsRead(), n.getCreatedAt());
        }
    }
}
