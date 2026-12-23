package com.lostfound.backend.service;

import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Pages;
import com.lostfound.backend.dto.NotificationDtos.NotificationView;
import com.lostfound.backend.entity.Notification;
import com.lostfound.backend.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void create(Long userId, String type, String title, String content, Long relatedId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(truncate(title, 100));
        notification.setContent(truncate(content, 500));
        notification.setRelatedId(relatedId);
        notification.setIsRead(false);
        notificationRepository.save(notification);
    }

    public PageResult<NotificationView> page(int page, int size) {
        Long userId = UserContext.require().id();
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId,
                Pages.ofLatest(page, size));
        return PageResult.of(result, result.getContent().stream().map(NotificationView::from).toList());
    }

    public long unreadCount() {
        return notificationRepository.countByUserIdAndIsReadFalse(UserContext.require().id());
    }

    @Transactional
    public void markRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("通知不存在"));
        Long userId = UserContext.require().id();
        if (!notification.getUserId().equals(userId)) {
            throw BusinessException.forbidden("无权操作该通知");
        }
        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public int markAllRead() {
        return notificationRepository.markAllRead(UserContext.require().id());
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
