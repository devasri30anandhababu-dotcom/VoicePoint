package com.voicepoint.config;

import com.voicepoint.entity.*;
import com.voicepoint.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final FeedbackCategoryRepository categoryRepository;
    private final FeedbackTypeRepository typeRepository;
    private final FeedbackCampaignRepository campaignRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${voicepoint.bootstrap.admin-name:System Administrator}")
    private String adminName;

    @Value("${voicepoint.bootstrap.admin-email:}")
    private String adminEmail;

    @Value("${voicepoint.bootstrap.admin-password:}")
    private String adminPassword;

    @Value("${voicepoint.bootstrap.seed-demo-staff:false}")
    private boolean seedDemoStaff;

    @Value("${voicepoint.bootstrap.demo-staff-password:}")
    private String demoStaffPassword;

    public DataInitializer(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            StaffProfileRepository staffProfileRepository,
            FeedbackCategoryRepository categoryRepository,
            FeedbackTypeRepository typeRepository,
            FeedbackCampaignRepository campaignRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.categoryRepository = categoryRepository;
        this.typeRepository = typeRepository;
        this.campaignRepository = campaignRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedCatalogsIfEmpty();
        seedAdminFromEnv();
        seedOptionalDemoStaff();
        seedOptionalDemoStudentsAndCampaigns();
    }

    private void seedCatalogsIfEmpty() {
        if (departmentRepository.count() == 0) {
            createDept("Human Resources", "HR", "Employee relations, workplace culture, hiring, and benefits.");
            createDept("IT Support", "IT", "Hardware, software, access management, and internal systems.");
            createDept("Facilities", "FAC", "Workspace maintenance, physical security, and building operations.");
            createDept("Finance", "FIN", "Payroll inquiries, reimbursements, procurement, and budgets.");
            createDept("Operations", "OPS", "Daily service delivery, workflows, and cross-team coordination.");
            createDept("Customer Service", "CS", "Client experience, support escalations, and service quality.");
        }
        if (categoryRepository.count() == 0) {
            createCategory("Workplace Culture", "Collaboration, inclusivity, and team environment feedback.");
            createCategory("Technical Issue", "Software outages, hardware faults, or access requests.");
            createCategory("Process Improvement", "Proposals to simplify workflows and reduce delays.");
            createCategory("Safety & Compliance", "Physical safety, policy adherence, and ethics reports.");
            createCategory("Compensation & Benefits", "Payroll, leave policies, and benefit programs.");
            createCategory("Service Quality", "Response speed, quality of support, and delivery standards.");
        }
        if (typeRepository.count() == 0) {
            createType("Complaint", "Report an issue, service gap, or negative experience.", false);
            createType("Suggestion", "Propose an idea or improvement for teams or facilities.", false);
            createType("Appreciation", "Recognize great work from a staff member or department.", false);
            createType("General Feedback", "Share observations, thoughts, or routine feedback.", false);
            createType("Service Request", "Request operational help or internal action.", false);
            createType("Confidential Report", "Sensitive report visible strictly to Admin accounts.", true);
        }
    }

    private void seedAdminFromEnv() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("Skipping initial Admin creation: set VOICEPOINT_ADMIN_EMAIL and VOICEPOINT_ADMIN_PASSWORD env vars.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail.trim())) {
            return;
        }
        User admin = new User();
        admin.setFullName(adminName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Initial Admin account created for configured email.");
    }

    private void seedOptionalDemoStaff() {
        if (!seedDemoStaff || demoStaffPassword == null || demoStaffPassword.isBlank()) {
            return;
        }
        Department hr = departmentRepository.findByCodeIgnoreCase("HR").orElse(null);
        Department it = departmentRepository.findByCodeIgnoreCase("IT").orElse(null);
        if (hr != null && !userRepository.existsByEmailIgnoreCase("hr.staff@voicepoint.local")) {
            createStaff("Priya Nair", "hr.staff@voicepoint.local", hr, "EMP-1001", "HR Relations Specialist");
        }
        if (it != null && !userRepository.existsByEmailIgnoreCase("it.staff@voicepoint.local")) {
            createStaff("Daniel Kim", "it.staff@voicepoint.local", it, "EMP-1002", "Senior IT Support Engineer");
        }
    }

    private void seedOptionalDemoStudentsAndCampaigns() {
        if (!seedDemoStaff || demoStaffPassword == null || demoStaffPassword.isBlank()) {
            return;
        }
        User teacher = userRepository.findByEmailIgnoreCase("hr.staff@voicepoint.local").orElse(null);
        Department hr = departmentRepository.findByCodeIgnoreCase("HR").orElse(null);
        if (teacher == null || hr == null) {
            return;
        }
        if (!userRepository.existsByEmailIgnoreCase("student@voicepoint.local")) {
            User student = new User();
            student.setFullName("Ananya Ramesh");
            student.setEmail("student@voicepoint.local");
            student.setPasswordHash(passwordEncoder.encode("Student@1234"));
            student.setRole(Role.USER);
            student.setRollNumber("STU-2026-01");
            student.setStudentDepartment(hr);
            student.setCreatedBy(teacher);
            student.setActive(true);
            userRepository.save(student);
        }
        if (campaignRepository.count() == 0) {
            FeedbackCategory cat = categoryRepository.findAll().stream().findFirst().orElse(null);
            FeedbackType type = typeRepository.findAll().stream().findFirst().orElse(null);
            if (cat != null && type != null) {
                createCampaign(
                        "Mid-Semester Course Feedback",
                        "Share your feedback about teaching pace, study materials, and practical sessions before the due date.",
                        hr, cat, type, teacher,
                        Instant.now().plus(3, ChronoUnit.DAYS)
                );
                createCampaign(
                        "Lab & Campus Facilities Review",
                        "Help us improve lab systems, seating, and campus support services.",
                        hr, cat, type, teacher,
                        Instant.now().plus(7, ChronoUnit.DAYS)
                );
                createCampaign(
                        "Orientation Week Feedback (Closed)",
                        "This form is past its due date and automatically locked.",
                        hr, cat, type, teacher,
                        Instant.now().minus(2, ChronoUnit.DAYS)
                );
            }
        }
    }

    private void createCampaign(String title, String desc, Department dept, FeedbackCategory cat, FeedbackType type, User creator, Instant dueAt) {
        FeedbackCampaign c = new FeedbackCampaign();
        c.setTitle(title);
        c.setDescription(desc);
        c.setDepartment(dept);
        c.setCategory(cat);
        c.setFeedbackType(type);
        c.setCreatedBy(creator);
        c.setDueAt(dueAt);
        c.setActive(true);
        campaignRepository.save(c);
    }

    private void createDept(String name, String code, String desc) {
        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        d.setDescription(desc);
        departmentRepository.save(d);
    }

    private void createCategory(String name, String desc) {
        FeedbackCategory c = new FeedbackCategory();
        c.setName(name);
        c.setDescription(desc);
        categoryRepository.save(c);
    }

    private void createType(String name, String desc, boolean defaultConfidential) {
        FeedbackType t = new FeedbackType();
        t.setName(name);
        t.setDescription(desc);
        t.setDefaultConfidential(defaultConfidential);
        typeRepository.save(t);
    }

    private void createStaff(String name, String email, Department dept, String code, String title) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(demoStaffPassword));
        u.setRole(Role.STAFF);
        u.setActive(true);
        userRepository.save(u);

        StaffProfile sp = new StaffProfile();
        sp.setUser(u);
        sp.setDepartment(dept);
        sp.setEmployeeCode(code);
        sp.setJobTitle(title);
        sp.setCanViewDepartmentFeedback(true);
        sp.setActive(true);
        staffProfileRepository.save(sp);
    }
}
