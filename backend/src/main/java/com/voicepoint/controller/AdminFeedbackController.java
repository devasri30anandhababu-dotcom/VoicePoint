package com.voicepoint.controller;

import com.voicepoint.dto.DashboardStatsDto;
import com.voicepoint.dto.FeedbackDtos.*;
import com.voicepoint.entity.FeedbackStatus;
import com.voicepoint.entity.Priority;
import com.voicepoint.entity.SubmissionMode;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.AdminAnalyticsService;
import com.voicepoint.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFeedbackController {
    private final FeedbackService feedbackService;
    private final AdminAnalyticsService analyticsService;

    public AdminFeedbackController(FeedbackService feedbackService, AdminAnalyticsService analyticsService) {
        this.feedbackService = feedbackService;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard/stats")
    public DashboardStatsDto stats() {
        return analyticsService.getAdminStats();
    }

    @GetMapping("/feedback")
    public PageResponse<FeedbackSummary> listAll(
            @RequestParam(required = false) FeedbackStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) SubmissionMode mode,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return feedbackService.listForAdmin(
                status, priority, mode, departmentId, categoryId, search,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @PostMapping("/feedback/{id}/assign")
    public FeedbackDetail assign(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest req
    ) {
        return feedbackService.assignStaff(principal.getId(), id, req);
    }

    @PutMapping("/feedback/{id}/priority")
    public FeedbackDetail updatePriority(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PriorityUpdateRequest req
    ) {
        return feedbackService.updatePriority(principal.getId(), id, req);
    }

    @PutMapping("/feedback/{id}/visibility")
    public FeedbackDetail updateVisibility(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody VisibilityUpdateRequest req
    ) {
        return feedbackService.updateVisibility(principal.getId(), id, req);
    }
}
