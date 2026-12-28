package com.voicepoint.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record DepartmentRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 32) String code,
            @Size(max = 500) String description,
            Boolean active
    ) {}

    public record DepartmentResponse(
            Long id,
            String name,
            String code,
            String description,
            boolean active,
            Instant createdAt
    ) {}

    public record CategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 400) String description,
            Boolean active
    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String description,
            boolean active,
            Instant createdAt
    ) {}

    public record FeedbackTypeRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 400) String description,
            Boolean defaultConfidential,
            Boolean active
    ) {}

    public record FeedbackTypeResponse(
            Long id,
            String name,
            String description,
            boolean defaultConfidential,
            boolean active,
            Instant createdAt
    ) {}

    public record StaffCreateRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Long departmentId,
            @NotBlank @Size(max = 50) String employeeCode,
            @NotBlank @Size(max = 120) String jobTitle,
            @Size(max = 40) String phone,
            Boolean canViewDepartmentFeedback
    ) {}

    public record StaffUpdateRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotNull Long departmentId,
            @NotBlank @Size(max = 120) String jobTitle,
            @Size(max = 40) String phone,
            Boolean canViewDepartmentFeedback,
            Boolean active
    ) {}

    public record StaffResponse(
            Long staffProfileId,
            Long userId,
            String fullName,
            String email,
            String phone,
            Long departmentId,
            String departmentName,
            String employeeCode,
            String jobTitle,
            boolean canViewDepartmentFeedback,
            boolean active,
            Instant createdAt
    ) {}

    public record PublicStaffOption(
            Long userId,
            String fullName,
            Long departmentId,
            String departmentName,
            String jobTitle
    ) {}

    public record UserStatusUpdateRequest(
            @NotNull Boolean active
    ) {}
}
