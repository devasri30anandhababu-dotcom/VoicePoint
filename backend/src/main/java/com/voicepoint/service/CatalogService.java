package com.voicepoint.service;

import com.voicepoint.dto.AuthDtos.UserResponse;
import com.voicepoint.dto.CatalogDtos.*;
import com.voicepoint.entity.*;
import com.voicepoint.exception.BadRequestException;
import com.voicepoint.exception.ConflictException;
import com.voicepoint.exception.ResourceNotFoundException;
import com.voicepoint.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {
    private final DepartmentRepository departmentRepository;
    private final FeedbackCategoryRepository categoryRepository;
    private final FeedbackTypeRepository typeRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public CatalogService(
            DepartmentRepository departmentRepository,
            FeedbackCategoryRepository categoryRepository,
            FeedbackTypeRepository typeRepository,
            StaffProfileRepository staffProfileRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService
    ) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.typeRepository = typeRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    // ---- Departments ----
    @Transactional(readOnly = true)
    public List<DepartmentResponse> listActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc().stream().map(this::toDept).toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listAllDepartments() {
        return departmentRepository.findAllByOrderByNameAsc().stream().map(this::toDept).toList();
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest req) {
        if (departmentRepository.findByNameIgnoreCase(req.name().trim()).isPresent()
                || departmentRepository.findByCodeIgnoreCase(req.code().trim()).isPresent()) {
            throw new ConflictException("Department name or code already exists.");
        }
        Department d = new Department();
        d.setName(req.name().trim());
        d.setCode(req.code().trim().toUpperCase());
        d.setDescription(req.description());
        d.setActive(req.active() == null || req.active());
        return toDept(departmentRepository.save(d));
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest req) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        d.setName(req.name().trim());
        d.setCode(req.code().trim().toUpperCase());
        d.setDescription(req.description());
        if (req.active() != null) d.setActive(req.active());
        return toDept(departmentRepository.save(d));
    }

    @Transactional
    public void deactivateDepartment(Long id) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        d.setActive(false);
        departmentRepository.save(d);
    }

    // ---- Categories ----
    @Transactional(readOnly = true)
    public List<CategoryResponse> listActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream().map(this::toCategory).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(this::toCategory).toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest req) {
        if (categoryRepository.findByNameIgnoreCase(req.name().trim()).isPresent()) {
            throw new ConflictException("Category already exists.");
        }
        FeedbackCategory c = new FeedbackCategory();
        c.setName(req.name().trim());
        c.setDescription(req.description());
        c.setActive(req.active() == null || req.active());
        return toCategory(categoryRepository.save(c));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest req) {
        FeedbackCategory c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        c.setName(req.name().trim());
        c.setDescription(req.description());
        if (req.active() != null) c.setActive(req.active());
        return toCategory(categoryRepository.save(c));
    }

    @Transactional
    public void deactivateCategory(Long id) {
        FeedbackCategory c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        c.setActive(false);
        categoryRepository.save(c);
    }

    // ---- Feedback Types ----
    @Transactional(readOnly = true)
    public List<FeedbackTypeResponse> listActiveTypes() {
        return typeRepository.findByActiveTrueOrderByNameAsc().stream().map(this::toType).toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackTypeResponse> listAllTypes() {
        return typeRepository.findAllByOrderByNameAsc().stream().map(this::toType).toList();
    }

    @Transactional
    public FeedbackTypeResponse createType(FeedbackTypeRequest req) {
        if (typeRepository.findByNameIgnoreCase(req.name().trim()).isPresent()) {
            throw new ConflictException("Feedback type already exists.");
        }
        FeedbackType t = new FeedbackType();
        t.setName(req.name().trim());
        t.setDescription(req.description());
        t.setDefaultConfidential(Boolean.TRUE.equals(req.defaultConfidential()));
        t.setActive(req.active() == null || req.active());
        return toType(typeRepository.save(t));
    }

    @Transactional
    public FeedbackTypeResponse updateType(Long id, FeedbackTypeRequest req) {
        FeedbackType t = typeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback type not found."));
        t.setName(req.name().trim());
        t.setDescription(req.description());
        if (req.defaultConfidential() != null) t.setDefaultConfidential(req.defaultConfidential());
        if (req.active() != null) t.setActive(req.active());
        return toType(typeRepository.save(t));
    }

    @Transactional
    public void deactivateType(Long id) {
        FeedbackType t = typeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback type not found."));
        t.setActive(false);
        typeRepository.save(t);
    }

    // ---- Staff & Users ----
    @Transactional(readOnly = true)
    public List<PublicStaffOption> listPublicStaffOptions() {
        return staffProfileRepository.findActiveWithDetails().stream()
                .map(sp -> new PublicStaffOption(
                        sp.getUser().getId(),
                        sp.getUser().getFullName(),
                        sp.getDepartment().getId(),
                        sp.getDepartment().getName(),
                        sp.getJobTitle()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> listAllStaff() {
        return staffProfileRepository.findAllWithDetails().stream().map(this::toStaff).toList();
    }

    @Transactional
    public StaffResponse createStaff(StaffCreateRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already registered.");
        }
        if (staffProfileRepository.findByEmployeeCodeIgnoreCase(req.employeeCode().trim()).isPresent()) {
            throw new ConflictException("Employee code already exists.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setRole(Role.STAFF);
        user.setActive(true);
        userRepository.save(user);

        StaffProfile sp = new StaffProfile();
        sp.setUser(user);
        sp.setDepartment(dept);
        sp.setEmployeeCode(req.employeeCode().trim().toUpperCase());
        sp.setJobTitle(req.jobTitle().trim());
        sp.setCanViewDepartmentFeedback(req.canViewDepartmentFeedback() == null || req.canViewDepartmentFeedback());
        sp.setActive(true);
        return toStaff(staffProfileRepository.save(sp));
    }

    @Transactional
    public StaffResponse updateStaff(Long staffProfileId, StaffUpdateRequest req) {
        StaffProfile sp = staffProfileRepository.findById(staffProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found."));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        User user = sp.getUser();
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        if (req.active() != null) {
            user.setActive(req.active());
            sp.setActive(req.active());
        }
        sp.setDepartment(dept);
        sp.setJobTitle(req.jobTitle().trim());
        if (req.canViewDepartmentFeedback() != null) {
            sp.setCanViewDepartmentFeedback(req.canViewDepartmentFeedback());
        }
        userRepository.save(user);
        return toStaff(staffProfileRepository.save(sp));
    }

    @Transactional
    public void deactivateStaff(Long staffProfileId) {
        StaffProfile sp = staffProfileRepository.findById(staffProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found."));
        sp.setActive(false);
        sp.getUser().setActive(false);
        userRepository.save(sp.getUser());
        staffProfileRepository.save(sp);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream().map(authService::toResponse).toList();
    }

    @Transactional
    public UserResponse updateUserStatus(Long userId, Long actingAdminId, boolean active) {
        if (userId.equals(actingAdminId) && !active) {
            throw new BadRequestException("You cannot deactivate your own admin account.");
        }
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setActive(active);
        return authService.toResponse(userRepository.save(u));
    }

    private DepartmentResponse toDept(Department d) {
        return new DepartmentResponse(d.getId(), d.getName(), d.getCode(), d.getDescription(), d.isActive(), d.getCreatedAt());
    }

    private CategoryResponse toCategory(FeedbackCategory c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.isActive(), c.getCreatedAt());
    }

    private FeedbackTypeResponse toType(FeedbackType t) {
        return new FeedbackTypeResponse(t.getId(), t.getName(), t.getDescription(), t.isDefaultConfidential(), t.isActive(), t.getCreatedAt());
    }

    private StaffResponse toStaff(StaffProfile sp) {
        return new StaffResponse(
                sp.getId(),
                sp.getUser().getId(),
                sp.getUser().getFullName(),
                sp.getUser().getEmail(),
                sp.getUser().getPhone(),
                sp.getDepartment().getId(),
                sp.getDepartment().getName(),
                sp.getEmployeeCode(),
                sp.getJobTitle(),
                sp.isCanViewDepartmentFeedback(),
                sp.isActive(),
                sp.getCreatedAt()
        );
    }
}
