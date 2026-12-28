package com.voicepoint.dto;

import java.time.Instant;
import java.util.List;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationItem(
            Long id,
            Long feedbackId,
            String title,
            String message,
            String type,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record NotificationListResponse(
            long unreadCount,
            List<NotificationItem> items
    ) {}
}
