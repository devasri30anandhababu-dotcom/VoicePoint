package com.voicepoint.dto;

import com.voicepoint.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @Size(max = 40) String phone,
            @Size(max = 50) String rollNumber,
            Long departmentId
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record ProfileUpdateRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @Size(max = 40) String phone
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            String phone,
            boolean active,
            Long departmentId,
            String departmentName,
            String jobTitle,
            String employeeCode,
            Instant createdAt
    ) {}
}
