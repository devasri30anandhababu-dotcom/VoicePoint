package com.voicepoint;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.voicepoint.entity.*;
import com.voicepoint.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VoicePointSecurityAndWorkflowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private StaffProfileRepository staffProfileRepository;
    @Autowired private FeedbackCategoryRepository categoryRepository;
    @Autowired private FeedbackTypeRepository typeRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Department hrDept;
    private Department itDept;
    private FeedbackCategory category;
    private FeedbackType complaintType;
    private FeedbackType confidentialType;
    private User hrStaff;

    @BeforeEach
    void setup() {
        hrDept = departmentRepository.findByCodeIgnoreCase("HR").orElseThrow();
        itDept = departmentRepository.findByCodeIgnoreCase("IT").orElseThrow();
        category = categoryRepository.findAll().get(0);
        complaintType = typeRepository.findByNameIgnoreCase("Complaint").orElseThrow();
        confidentialType = typeRepository.findByNameIgnoreCase("Confidential Report").orElseThrow();

        if (!userRepository.existsByEmailIgnoreCase("test.admin@voicepoint.local")) {
            User admin = new User();
            admin.setFullName("Test Admin");
            admin.setEmail("test.admin@voicepoint.local");
            admin.setPasswordHash(passwordEncoder.encode("TestAdmin!234"));
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
        }

        hrStaff = userRepository.findByEmailIgnoreCase("test.hr@voicepoint.local").orElseGet(() -> {
            User u = new User();
            u.setFullName("HR Test Staff");
            u.setEmail("test.hr@voicepoint.local");
            u.setPasswordHash(passwordEncoder.encode("TestStaff!234"));
            u.setRole(Role.STAFF);
            u = userRepository.save(u);
            StaffProfile sp = new StaffProfile();
            sp.setUser(u);
            sp.setDepartment(hrDept);
            sp.setEmployeeCode("TST-HR-1");
            sp.setJobTitle("HR Analyst");
            sp.setCanViewDepartmentFeedback(true);
            staffProfileRepository.save(sp);
            return u;
        });
    }

    @Test
    void anonymousFeedbackDetachesIdentityAndTracksWithHashedSecret() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Breakroom lighting issue",
                "description", "The overhead lights on floor 3 flicker continuously throughout the day.",
                "feedbackTypeId", complaintType.getId(),
                "categoryId", category.getId(),
                "departmentId", itDept.getId(),
                "visibility", "DEPARTMENT_ONLY",
                "priority", "MEDIUM"
        ));

        MvcResult res = mockMvc.perform(post("/api/feedback/anonymous")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingCode").isNotEmpty())
                .andExpect(jsonPath("$.trackingSecret").isNotEmpty())
                .andReturn();

        JsonNode receipt = objectMapper.readTree(res.getResponse().getContentAsString());
        String code = receipt.get("trackingCode").asText();
        String secret = receipt.get("trackingSecret").asText();
        long id = receipt.get("feedbackId").asLong();

        Feedback saved = feedbackRepository.findById(id).orElseThrow();
        assertThat(saved.getSubmittedByUser()).isNull();
        assertThat(saved.getTrackingSecretHash()).isNotEqualTo(secret);
        assertThat(passwordEncoder.matches(secret, saved.getTrackingSecretHash())).isTrue();

        // Valid secret succeeds
        mockMvc.perform(post("/api/feedback/anonymous/track")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trackingCode", code, "trackingSecret", secret))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submitterDisplay").value("Anonymous"));

        // Invalid secret rejected
        mockMvc.perform(post("/api/feedback/anonymous/track")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trackingCode", code, "trackingSecret", "WRONG-SECRET"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void confidentialFeedbackIsStrictlyHiddenFromStaffEvenWhenTargeted() throws Exception {
        MockHttpSession userSession = registerAndLogin("alice@voicepoint.local", "AliceUser!234");

        String confBody = objectMapper.writeValueAsString(Map.of(
                "title", "Sensitive ethics report",
                "description", "Reporting a sensitive matter that must remain strictly confidential to leadership.",
                "feedbackTypeId", confidentialType.getId(),
                "categoryId", category.getId(),
                "departmentId", hrDept.getId(),
                "targetStaffUserId", hrStaff.getId(),
                "submissionMode", "CONFIDENTIAL",
                "priority", "HIGH"
        ));

        MvcResult createRes = mockMvc.perform(post("/api/feedback")
                        .session(userSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(confBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visibility").value("ADMIN_ONLY"))
                .andReturn();

        long confId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Staff tries direct access -> 403
        MockHttpSession staffSession = login("test.hr@voicepoint.local", "TestStaff!234");
        mockMvc.perform(get("/api/staff/feedback/" + confId).session(staffSession))
                .andExpect(status().isForbidden());

        // Staff list must never contain confidential item
        MvcResult staffList = mockMvc.perform(get("/api/staff/feedback").session(staffSession))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(staffList.getResponse().getContentAsString()).doesNotContain("Sensitive ethics report");

        // Staff cannot hit admin endpoints -> 403
        mockMvc.perform(get("/api/admin/dashboard/stats").session(staffSession))
                .andExpect(status().isForbidden());

        // Admin CAN access confidential feedback
        MockHttpSession adminSession = login("test.admin@voicepoint.local", "TestAdmin!234");
        mockMvc.perform(get("/api/staff/feedback/" + confId).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Sensitive ethics report"));
    }

    @Test
    void usersCannotAccessOtherUsersFeedbackOrAdminRoutes() throws Exception {
        MockHttpSession bob = registerAndLogin("bob@voicepoint.local", "BobSecure!234");
        MockHttpSession carol = registerAndLogin("carol@voicepoint.local", "CarolSec!234");

        String payload = objectMapper.writeValueAsString(Map.of(
                "title", "Bob private suggestion",
                "description", "A detailed improvement suggestion belonging strictly to Bob's account.",
                "feedbackTypeId", complaintType.getId(),
                "categoryId", category.getId(),
                "departmentId", hrDept.getId(),
                "submissionMode", "IDENTIFIED",
                "priority", "LOW"
        ));

        MvcResult res = mockMvc.perform(post("/api/feedback")
                        .session(bob).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        long id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/feedback/" + id).session(carol))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/feedback").session(carol))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession registerAndLogin(String email, String password) throws Exception {
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "fullName", email.split("@")[0],
                                    "email", email,
                                    "password", password
                            ))))
                    .andExpect(status().isCreated());
        }
        return login(email, password);
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
