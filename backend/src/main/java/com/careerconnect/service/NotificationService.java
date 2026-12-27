package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.Notification;
import com.careerconnect.entity.User;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User user, NotificationType type, String title, String message, String actionUrl) {
        if (user == null) {
            return;
        }
        notificationRepository.save(new Notification(user, type, title, message, actionUrl));
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getForUser(UUID userId, Pageable pageable) {
        Page<NotificationDto> page = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationDto::from);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationDto.from(notification);
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notificationRepository.markAllRead(userId, Instant.now());
    }

    public record NotificationDto(
            UUID id,
            NotificationType type,
            String title,
            String message,
            String actionUrl,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {
        public static NotificationDto from(Notification n) {
            return new NotificationDto(
                    n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                    n.getActionUrl(), n.isRead(), n.getReadAt(), n.getCreatedAt()
            );
        }
    }
}
