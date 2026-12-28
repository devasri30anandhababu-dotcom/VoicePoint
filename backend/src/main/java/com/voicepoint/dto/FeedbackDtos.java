package com.voicepoint.dto;

import com.voicepoint.entity.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class FeedbackDtos {
    private FeedbackDtos() {}

    public record CreateFeedbackRequest(
            @NotBlank @Size(min = 3, max = 200) String title,
            @NotBlank @Size(min = 10, max = 5000) String description,
            @NotNull Long feedbackTypeId,
            @NotNull Long categoryId,
            @NotNull Long departmentId,
            Long targetStaffUserId,
            @NotNull SubmissionMode submissionMode,
            Visibility visibility,
            Priority priority,
            @Min(1) @Max(5) Integer rating
    ) {}

    public record AnonymousCreateRequest(
            @NotBlank @Size(min = 3, max = 200) String title,
            @NotBlank @Size(min = 10, max = 5000) String description,
            @NotNull Long feedbackTypeId,
            @NotNull Long categoryId,
            @NotNull Long departmentId,
            Long targetStaffUserId,
            Visibility visibility,
            Priority priority,
            @Min(1) @Max(5) Integer rating
    ) {}

    public record AnonymousSubmissionReceipt(
            Long feedbackId,
            String trackingCode,
            String trackingSecret,
            String notice,
            Instant createdAt
    ) {}

    public record AnonymousTrackRequest(
            @NotBlank String trackingCode,
            @NotBlank String trackingSecret
    ) {}

    public record UpdateFeedbackRequest(
            @Size(min = 3, max = 200) String title,
            @Size(min = 10, max = 5000) String description,
            @Min(1) @Max(5) Integer rating,
            Boolean reopen,
            @Size(max = 500) String reopenReason
    ) {}

    public record StatusUpdateRequest(
            @NotNull FeedbackStatus status,
            @Size(max = 2000) String resolutionNotes
    ) {}

    public record PriorityUpdateRequest(
            @NotNull Priority priority,
            @Size(max = 500) String notes
    ) {}

    public record VisibilityUpdateRequest(
            @NotNull Visibility visibility,
            @Size(max = 500) String notes
    ) {}

    public record AssignStaffRequest(
            @NotNull Long staffUserId,
            @Size(max = 500) String assignmentNotes
    ) {}

    public record CreateResponseRequest(
            @NotBlank @Size(min = 2, max = 4000) String message,
            Boolean internalNote
    ) {}

    public record ResponseItem(
            Long id,
            String responderName,
            String responderRole,
            String message,
            boolean internalNote,
            Instant createdAt
    ) {}

    public record HistoryItem(
            Long id,
            String actorName,
            String action,
            String oldValue,
            String newValue,
            String notes,
            Instant createdAt
    ) {}

    public record FeedbackSummary(
            Long id,
            String title,
            String feedbackTypeName,
            String categoryName,
            Long departmentId,
            String departmentName,
            SubmissionMode submissionMode,
            Visibility visibility,
            FeedbackStatus status,
            Priority priority,
            Integer rating,
            String submitterDisplay,
            String assignedStaffName,
            String targetStaffName,
            String trackingCode,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record FeedbackDetail(
            Long id,
            String title,
            String description,
            Long feedbackTypeId,
            String feedbackTypeName,
            Long categoryId,
            String categoryName,
            Long departmentId,
            String departmentName,
            SubmissionMode submissionMode,
            Visibility visibility,
            FeedbackStatus status,
            Priority priority,
            Integer rating,
            String resolutionNotes,
            String submitterDisplay,
            Long targetStaffUserId,
            String targetStaffName,
            Long assignedStaffUserId,
            String assignedStaffName,
            String trackingCode,
            Instant resolvedAt,
            Instant createdAt,
            Instant updatedAt,
            List<ResponseItem> responses,
            List<HistoryItem> history
    ) {}

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}
