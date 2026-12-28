package com.voicepoint.service;

import com.voicepoint.dto.CatalogDtos.UserStatusUpdateRequest;
import com.voicepoint.dto.FeedbackDtos.FeedbackDetail;
import com.voicepoint.dto.PortalDtos.*;
import com.voicepoint.entity.*;
import com.voicepoint.exception.BadRequestException;
import com.voicepoint.exception.ConflictException;
import com.voicepoint.exception.ForbiddenAccessException;
import com.voicepoint.exception.ResourceNotFoundException;
import com.voicepoint.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PortalService {
    private final UserRepository userRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final DepartmentRepository departmentRepository;
    private final FeedbackCategoryRepository categoryRepository;
    private final FeedbackTypeRepository typeRepository;
    private final FeedbackCampaignRepository campaignRepository;
    private final FeedbackRepository feedbackRepository;
    private final FeedbackHistoryRepository historyRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final FeedbackMapper feedbackMapper;

    public PortalService(
            UserRepository userRepository,
            StaffProfileRepository staffProfileRepository,
            DepartmentRepository departmentRepository,
            FeedbackCategoryRepository categoryRepository,
            FeedbackTypeRepository typeRepository,
            FeedbackCampaignRepository campaignRepository,
            FeedbackRepository feedbackRepository,
            FeedbackHistoryRepository historyRepository,
            NotificationService notificationService,
            PasswordEncoder passwordEncoder,
            FeedbackMapper feedbackMapper
    ) {
        this.userRepository = userRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.typeRepository = typeRepository;
        this.campaignRepository = campaignRepository;
        this.feedbackRepository = feedbackRepository;
        this.historyRepository = historyRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
        this.feedbackMapper = feedbackMapper;
    }

    // ---- Students (Added by Teachers / Staff or Admin) ----

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents(Long actingUserId, Role actingRole) {
        List<User> students = (actingRole == Role.ADMIN)
                ? userRepository.findByRoleOrderByCreatedAtDesc(Role.USER)
                : userRepository.findByRoleAndCreatedByIdOrderByCreatedAtDesc(Role.USER, actingUserId);
        return students.stream().map(this::toStudentResponse).toList();
    }

    @Transactional
    public StudentResponse createStudent(Long actingUserId, Role actingRole, StudentCreateRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User creator = userRepository.findById(actingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Creator account not found."));

        Department dept = null;
        if (req.departmentId() != null) {
            dept = departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        } else if (actingRole == Role.STAFF) {
            dept = staffProfileRepository.findByUserId(actingUserId)
                    .map(StaffProfile::getDepartment)
                    .orElse(null);
        }

        User student = new User();
        student.setFullName(req.fullName().trim());
        student.setEmail(email);
        student.setPasswordHash(passwordEncoder.encode(req.password()));
        student.setRole(Role.USER);
        student.setRollNumber(req.rollNumber() != null && !req.rollNumber().isBlank() ? req.rollNumber().trim().toUpperCase() : null);
        student.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        student.setStudentDepartment(dept);
        student.setCreatedBy(creator);
        student.setActive(true);
        return toStudentResponse(userRepository.save(student));
    }

    @Transactional
    public StudentResponse updateStudentStatus(Long actingUserId, Role actingRole, Long studentId, UserStatusUpdateRequest req) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (student.getRole() != Role.USER) {
            throw new BadRequestException("Target account is not a student account.");
        }
        if (actingRole != Role.ADMIN) {
            Long creatorId = student.getCreatedBy() != null ? student.getCreatedBy().getId() : null;
            if (!actingUserId.equals(creatorId)) {
                throw new ForbiddenAccessException("You can only manage students you added.");
            }
        }
        student.setActive(req.active());
        return toStudentResponse(userRepository.save(student));
    }

    // ---- Feedback Campaigns (Due Date & Time managed by Staff / Teachers) ----

    @Transactional(readOnly = true)
    public List<CampaignResponse> listCampaignsForStaff(Long actingUserId, Role actingRole) {
        List<FeedbackCampaign> list = (actingRole == Role.ADMIN)
                ? campaignRepository.findAllWithDetails()
                : campaignRepository.findByCreatorWithDetails(actingUserId);
        return list.stream().map(this::toCampaignResponse).toList();
    }

    @Transactional
    public CampaignResponse createCampaign(Long actingUserId, Role actingRole, CampaignCreateRequest req) {
        User creator = userRepository.findById(actingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff account not found."));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        FeedbackCategory cat = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        FeedbackType type = typeRepository.findById(req.feedbackTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Feedback type not found."));

        FeedbackCampaign c = new FeedbackCampaign();
        c.setTitle(req.title().trim());
        c.setDescription(req.description() != null ? req.description().trim() : null);
        c.setDepartment(dept);
        c.setCategory(cat);
        c.setFeedbackType(type);
        c.setCreatedBy(creator);
        c.setDueAt(req.dueAt());
        c.setActive(true);
        return toCampaignResponse(campaignRepository.save(c));
    }

    @Transactional
    public CampaignResponse updateCampaignDueDate(Long actingUserId, Role actingRole, Long campaignId, CampaignDueDateRequest req) {
        FeedbackCampaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback form not found."));
        if (actingRole != Role.ADMIN && !c.getCreatedBy().getId().equals(actingUserId)) {
            throw new ForbiddenAccessException("You can only update due dates for your own feedback forms.");
        }
        c.setDueAt(req.dueAt());
        return toCampaignResponse(campaignRepository.save(c));
    }

    @Transactional(readOnly = true)
    public CampaignReportResponse getCampaignReport(Long actingUserId, Role actingRole, Long campaignId) {
        FeedbackCampaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback form not found."));
        if (actingRole != Role.ADMIN && !c.getCreatedBy().getId().equals(actingUserId)) {
            throw new ForbiddenAccessException("You can only view reports for your own feedback forms.");
        }

        List<User> students = userRepository.findByRoleAndStudentDepartmentIdAndActiveTrueOrderByFullNameAsc(
                Role.USER, c.getDepartment().getId()
        );
        Map<Long, Feedback> submittedByStudent = feedbackRepository.findByCampaignId(campaignId).stream()
                .filter(f -> f.getSubmittedByUser() != null)
                .collect(Collectors.toMap(
                        f -> f.getSubmittedByUser().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        List<CampaignStudentStatusItem> items = students.stream().map(s -> {
            Feedback fb = submittedByStudent.get(s.getId());
            return new CampaignStudentStatusItem(
                    s.getId(),
                    s.getFullName(),
                    s.getEmail(),
                    s.getRollNumber(),
                    s.getStudentDepartment() != null ? s.getStudentDepartment().getName() : c.getDepartment().getName(),
                    fb != null ? "SUBMITTED" : "PENDING",
                    fb != null ? fb.getId() : null,
                    fb != null ? fb.getCreatedAt() : null
            );
        }).toList();

        long submittedCount = items.stream().filter(i -> "SUBMITTED".equals(i.status())).count();
        long pendingCount = items.size() - submittedCount;

        return new CampaignReportResponse(
                c.getId(),
                c.getTitle(),
                c.getDepartment().getName(),
                c.getDueAt(),
                Instant.now().isAfter(c.getDueAt()),
                items.size(),
                submittedCount,
                pendingCount,
                items
        );
    }

    @Transactional
    public NotifyResultResponse notifyPendingForCampaign(Long actingUserId, Role actingRole, Long campaignId, Long singleStudentId) {
        FeedbackCampaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback form not found."));
        if (actingRole != Role.ADMIN && !c.getCreatedBy().getId().equals(actingUserId)) {
            throw new ForbiddenAccessException("You can only notify students for your own feedback forms.");
        }

        List<User> students = userRepository.findByRoleAndStudentDepartmentIdAndActiveTrueOrderByFullNameAsc(
                Role.USER, c.getDepartment().getId()
        );
        Map<Long, Feedback> submittedByStudent = feedbackRepository.findByCampaignId(campaignId).stream()
                .filter(f -> f.getSubmittedByUser() != null)
                .collect(Collectors.toMap(
                        f -> f.getSubmittedByUser().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        int count = 0;
        for (User s : students) {
            if (submittedByStudent.containsKey(s.getId())) continue;
            if (singleStudentId != null && !singleStudentId.equals(s.getId())) continue;
            String title = "Pending Feedback Reminder: " + c.getTitle();
            String msg = "Your feedback for '" + c.getTitle() + "' (" + c.getDepartment().getName()
                    + ") is pending. Please submit it from your dashboard before the due date.";
            notificationService.notify(s, null, title, msg, "REMINDER");
            count++;
        }

        String resultMsg = count == 0
                ? "No pending students to notify."
                : "Reminder sent to " + count + " pending student" + (count == 1 ? "" : "s") + ".";
        return new NotifyResultResponse(count, resultMsg);
    }

    // ---- Student View (Pending / Submitted / Expired) ----

    @Transactional(readOnly = true)
    public List<StudentCampaignStatusItem> listCampaignsForStudent(Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        Long deptId = student.getStudentDepartment() != null ? student.getStudentDepartment().getId() : null;
        List<FeedbackCampaign> campaigns = campaignRepository.findActiveForDepartment(deptId);

        Map<Long, Feedback> submittedByCampaign = feedbackRepository.findBySubmittedByUserIdAndCampaignIsNotNull(studentId)
                .stream()
                .collect(Collectors.toMap(
                        f -> f.getCampaign().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        Instant now = Instant.now();
        return campaigns.stream().map(c -> {
            Feedback existing = submittedByCampaign.get(c.getId());
            String status;
            Long feedbackId = null;
            Instant submittedAt = null;
            if (existing != null) {
                status = "SUBMITTED";
                feedbackId = existing.getId();
                submittedAt = existing.getCreatedAt();
            } else if (now.isAfter(c.getDueAt())) {
                status = "EXPIRED";
            } else {
                status = "PENDING";
            }
            return new StudentCampaignStatusItem(
                    c.getId(),
                    c.getTitle(),
                    c.getDescription(),
                    c.getDepartment().getName(),
                    c.getCategory().getName(),
                    c.getFeedbackType().getName(),
                    c.getCreatedBy().getFullName(),
                    c.getDueAt(),
                    status,
                    feedbackId,
                    submittedAt
            );
        }).toList();
    }

    @Transactional
    public FeedbackDetail submitCampaignFeedback(Long studentId, Long campaignId, StudentCampaignSubmitRequest req) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        FeedbackCampaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback form not found."));

        if (!campaign.isActive()) {
            throw new BadRequestException("This feedback form is no longer active.");
        }
        if (Instant.now().isAfter(campaign.getDueAt())) {
            throw new BadRequestException("Due date has passed. This feedback form is closed and cannot be submitted.");
        }
        if (feedbackRepository.findFirstByCampaignIdAndSubmittedByUserId(campaignId, studentId).isPresent()) {
            throw new ConflictException("You have already submitted feedback for this form.");
        }

        Feedback f = new Feedback();
        f.setTitle(campaign.getTitle());
        f.setDescription(req.description().trim());
        f.setFeedbackType(campaign.getFeedbackType());
        f.setCategory(campaign.getCategory());
        f.setDepartment(campaign.getDepartment());
        f.setTargetStaffUser(campaign.getCreatedBy());
        f.setSubmittedByUser(student);
        f.setCampaign(campaign);
        f.setSubmissionMode(SubmissionMode.IDENTIFIED);
        f.setVisibility(Visibility.DEPARTMENT_ONLY);
        f.setStatus(FeedbackStatus.SUBMITTED);
        f.setPriority(Priority.MEDIUM);
        f.setRating(req.rating());
        feedbackRepository.save(f);

        FeedbackHistory h = new FeedbackHistory();
        h.setFeedback(f);
        h.setActorUser(student);
        h.setAction("CREATED");
        h.setNewValue(FeedbackStatus.SUBMITTED.name());
        h.setNotes("Submitted for scheduled feedback form: " + campaign.getTitle());
        historyRepository.save(h);

        return feedbackMapper.toDetail(f, true, false);
    }

    private StudentResponse toStudentResponse(User u) {
        return new StudentResponse(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getRollNumber(),
                u.getPhone(),
                u.getStudentDepartment() != null ? u.getStudentDepartment().getId() : null,
                u.getStudentDepartment() != null ? u.getStudentDepartment().getName() : "All Departments",
                u.getCreatedBy() != null ? u.getCreatedBy().getFullName() : "System",
                u.isActive(),
                u.getCreatedAt()
        );
    }

    private CampaignResponse toCampaignResponse(FeedbackCampaign c) {
        boolean expired = Instant.now().isAfter(c.getDueAt());
        long count = feedbackRepository.countByCampaignId(c.getId());
        return new CampaignResponse(
                c.getId(),
                c.getTitle(),
                c.getDescription(),
                c.getDepartment().getId(),
                c.getDepartment().getName(),
                c.getCategory().getId(),
                c.getCategory().getName(),
                c.getFeedbackType().getId(),
                c.getFeedbackType().getName(),
                c.getCreatedBy().getFullName(),
                c.getDueAt(),
                c.isActive(),
                expired,
                count,
                c.getCreatedAt()
        );
    }
}
