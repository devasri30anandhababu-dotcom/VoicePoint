package com.voicepoint.controller;

import com.voicepoint.dto.FeedbackDtos.*;
import com.voicepoint.entity.FeedbackStatus;
import com.voicepoint.entity.Priority;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/staff/feedback")
@PreAuthorize("hasAnyRole('STAFF','ADMIN')")
public class StaffFeedbackController {
    private final FeedbackService feedbackService;

    public StaffFeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping
    public PageResponse<FeedbackSummary> list(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) FeedbackStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return feedbackService.listForStaff(
                principal.getId(), principal.getRole(), status, priority, search,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/{id}")
    public FeedbackDetail getOne(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id
    ) {
        return feedbackService.getForStaff(principal.getId(), principal.getRole(), id);
    }

    @PutMapping("/{id}/status")
    public FeedbackDetail updateStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest req
    ) {
        return feedbackService.updateStatus(principal.getId(), principal.getRole(), id, req);
    }

    @PostMapping("/{id}/responses")
    public FeedbackDetail addResponse(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CreateResponseRequest req
    ) {
        return feedbackService.addResponse(principal.getId(), principal.getRole(), id, req);
    }
}
