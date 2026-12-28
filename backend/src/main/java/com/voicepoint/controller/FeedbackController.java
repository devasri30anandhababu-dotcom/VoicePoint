package com.voicepoint.controller;

import com.voicepoint.dto.FeedbackDtos.*;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.AdminAnalyticsService;
import com.voicepoint.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {
    private final FeedbackService feedbackService;
    private final AdminAnalyticsService analyticsService;

    public FeedbackController(FeedbackService feedbackService, AdminAnalyticsService analyticsService) {
        this.feedbackService = feedbackService;
        this.analyticsService = analyticsService;
    }

    @PostMapping
    public ResponseEntity<FeedbackDetail> create(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CreateFeedbackRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.createAuthenticatedFeedback(principal.getId(), req));
    }

    @PostMapping("/anonymous")
    public ResponseEntity<AnonymousSubmissionReceipt> createAnonymous(@Valid @RequestBody AnonymousCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.createAnonymousFeedback(req));
    }

    @PostMapping("/anonymous/track")
    public ResponseEntity<FeedbackDetail> trackAnonymous(@Valid @RequestBody AnonymousTrackRequest req) {
        return ResponseEntity.ok(feedbackService.trackAnonymous(req));
    }

    @GetMapping("/my")
    public PageResponse<FeedbackSummary> myFeedback(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return feedbackService.listMyFeedback(principal.getId(), PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/my/summary")
    public Map<String, Long> mySummary(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return analyticsService.getUserCounts(principal.getId());
    }

    @GetMapping("/{id}")
    public FeedbackDetail getById(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id
    ) {
        return feedbackService.getMyFeedbackDetail(principal.getId(), principal.getRole(), id);
    }

    @PutMapping("/{id}")
    public FeedbackDetail update(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateFeedbackRequest req
    ) {
        return feedbackService.updateOwnFeedback(principal.getId(), id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id
    ) {
        feedbackService.deleteOwnFeedback(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
