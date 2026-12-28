package com.voicepoint.service;

import com.voicepoint.dto.NotificationDtos.*;
import com.voicepoint.entity.Feedback;
import com.voicepoint.entity.Notification;
import com.voicepoint.entity.User;
import com.voicepoint.exception.ResourceNotFoundException;
import com.voicepoint.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User recipient, Feedback feedback, String title, String message, String type) {
        if (recipient == null) return;
        Notification n = new Notification();
        n.setRecipientUser(recipient);
        n.setFeedback(feedback);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type != null ? type : "INFO");
        n.setRead(false);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public NotificationListResponse listForUser(Long userId) {
        List<NotificationItem> items = notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(n -> new NotificationItem(
                        n.getId(),
                        n.getFeedback() != null ? n.getFeedback().getId() : null,
                        n.getTitle(),
                        n.getMessage(),
                        n.getType(),
                        n.isRead(),
                        n.getReadAt(),
                        n.getCreatedAt()
                ))
                .toList();
        long unread = notificationRepository.countByRecipientUserIdAndReadFalse(userId);
        return new NotificationListResponse(unread, items);
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            notificationRepository.save(n);
        }
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllReadForUser(userId, Instant.now());
    }
}
