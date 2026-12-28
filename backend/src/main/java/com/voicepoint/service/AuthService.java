package com.voicepoint.service;

import com.voicepoint.dto.AuthDtos.*;
import com.voicepoint.entity.Department;
import com.voicepoint.entity.Role;
import com.voicepoint.entity.StaffProfile;
import com.voicepoint.entity.User;
import com.voicepoint.exception.ConflictException;
import com.voicepoint.exception.ResourceNotFoundException;
import com.voicepoint.repository.DepartmentRepository;
import com.voicepoint.repository.StaffProfileRepository;
import com.voicepoint.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            StaffProfileRepository staffProfileRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        Department dept = null;
        if (req.departmentId() != null) {
            dept = departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected department/class not found."));
        }
        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        user.setRollNumber(req.rollNumber() != null && !req.rollNumber().isBlank() ? req.rollNumber().trim().toUpperCase() : null);
        user.setStudentDepartment(dept);
        user.setRole(Role.USER);
        user.setActive(true);
        userRepository.save(user);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone() != null ? req.phone().trim() : null);
        userRepository.save(user);
        return toResponse(user);
    }

    public UserResponse toResponse(User user) {
        StaffProfile sp = (user.getRole() == Role.STAFF)
                ? staffProfileRepository.findByUserId(user.getId()).orElse(null)
                : null;
        Long deptId = sp != null ? sp.getDepartment().getId()
                : (user.getStudentDepartment() != null ? user.getStudentDepartment().getId() : null);
        String deptName = sp != null ? sp.getDepartment().getName()
                : (user.getStudentDepartment() != null ? user.getStudentDepartment().getName() : null);
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getPhone(),
                user.isActive(),
                deptId,
                deptName,
                sp != null ? sp.getJobTitle() : null,
                sp != null ? sp.getEmployeeCode() : user.getRollNumber(),
                user.getCreatedAt()
        );
    }
}
