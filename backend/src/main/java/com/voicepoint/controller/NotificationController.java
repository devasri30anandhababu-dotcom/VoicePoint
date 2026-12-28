package com.voicepoint.controller;

import com.voicepoint.dto.NotificationDtos.NotificationListResponse;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public NotificationListResponse list(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return notificationService.listForUser(principal.getId());
    }

    @PutMapping("/{id}/read")
    public Map<String, String> markRead(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id
    ) {
        notificationService.markRead(id, principal.getId());
        return Map.of("message", "Marked as read.");
    }

    @PutMapping("/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return Map.of("updated", notificationService.markAllRead(principal.getId()));
    }
}
