package com.voicepoint.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class PortalDtos {
    private PortalDtos() {}

    public record StudentCreateRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 50) String rollNumber,
            @Size(max = 40) String phone,
            Long departmentId
    ) {}

    public record StudentResponse(
            Long id,
            String fullName,
            String email,
            String rollNumber,
            String phone,
            Long departmentId,
            String departmentName,
            String addedByName,
            boolean active,
            Instant createdAt
    ) {}

    public record CampaignCreateRequest(
            @NotBlank @Size(min = 3, max = 200) String title,
            @Size(max = 2000) String description,
            @NotNull Long departmentId,
            @NotNull Long categoryId,
            @NotNull Long feedbackTypeId,
            @NotNull Instant dueAt
    ) {}

    public record CampaignDueDateRequest(
            @NotNull Instant dueAt
    ) {}

    public record CampaignResponse(
            Long id,
            String title,
            String description,
            Long departmentId,
            String departmentName,
            Long categoryId,
            String categoryName,
            Long feedbackTypeId,
            String feedbackTypeName,
            String createdByName,
            Instant dueAt,
            boolean active,
            boolean expired,
            long submissionCount,
            Instant createdAt
    ) {}

    public record StudentCampaignStatusItem(
            Long campaignId,
            String title,
            String description,
            String departmentName,
            String categoryName,
            String feedbackTypeName,
            String createdByName,
            Instant dueAt,
            String status, // SUBMITTED, PENDING, EXPIRED
            Long feedbackId,
            Instant submittedAt
    ) {}

    public record StudentCampaignSubmitRequest(
            @NotBlank @Size(min = 10, max = 5000) String description,
            @Min(1) @Max(5) Integer rating
    ) {}

    public record CampaignStudentStatusItem(
            Long studentId,
            String fullName,
            String email,
            String rollNumber,
            String departmentName,
            String status, // SUBMITTED or PENDING
            Long feedbackId,
            Instant submittedAt
    ) {}

    public record CampaignReportResponse(
            Long campaignId,
            String title,
            String departmentName,
            Instant dueAt,
            boolean expired,
            long totalStudents,
            long submittedCount,
            long pendingCount,
            java.util.List<CampaignStudentStatusItem> students
    ) {}

    public record NotifyResultResponse(
            int notifiedCount,
            String message
    ) {}
}
