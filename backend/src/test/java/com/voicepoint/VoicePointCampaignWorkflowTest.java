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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VoicePointCampaignWorkflowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private StaffProfileRepository staffProfileRepository;
    @Autowired private FeedbackCategoryRepository categoryRepository;
    @Autowired private FeedbackTypeRepository typeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Department csDept;
    private FeedbackCategory category;
    private FeedbackType feedbackType;

    @BeforeEach
    void setup() {
        csDept = departmentRepository.findByCodeIgnoreCase("CS").orElseThrow();
        category = categoryRepository.findAll().get(0);
        feedbackType = typeRepository.findAll().get(0);

        if (!userRepository.existsByEmailIgnoreCase("campaign.staff@voicepoint.local")) {
            User staff = new User();
            staff.setFullName("Campaign Teacher");
            staff.setEmail("campaign.staff@voicepoint.local");
            staff.setPasswordHash(passwordEncoder.encode("StaffPass!23"));
            staff.setRole(Role.STAFF);
            staff.setActive(true);
            staff = userRepository.save(staff);

            StaffProfile sp = new StaffProfile();
            sp.setUser(staff);
            sp.setDepartment(csDept);
            sp.setEmployeeCode("CMP-STF-1");
            sp.setJobTitle("Assistant Professor");
            sp.setCanViewDepartmentFeedback(true);
            sp.setActive(true);
            staffProfileRepository.save(sp);
        }
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void studentRegistersSeesPendingAndExpiredCampaignsAndStaffTracksReport() throws Exception {
        // 1. Register a student in CS department
        String regBody = objectMapper.writeValueAsString(Map.of(
                "fullName", "Asha Student",
                "email", "asha.student@voicepoint.local",
                "password", "StudentPass!23",
                "rollNumber", "CS-2026-01",
                "departmentId", csDept.getId()
        ));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.departmentName").value(csDept.getName()));

        // 2. Staff creates an open campaign (due in 2 days) and an expired campaign (due yesterday)
        MockHttpSession staffSession = login("campaign.staff@voicepoint.local", "StaffPass!23");

        String openPayload = objectMapper.writeValueAsString(Map.of(
                "title", "Unit Test 1 Feedback",
                "description", "Share your feedback on the syllabus coverage.",
                "departmentId", csDept.getId(),
                "categoryId", category.getId(),
                "feedbackTypeId", feedbackType.getId(),
                "dueAt", Instant.now().plus(2, ChronoUnit.DAYS).toString()
        ));
        MvcResult openRes = mockMvc.perform(post("/api/staff/campaigns")
                        .session(staffSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(openPayload))
                .andExpect(status().isCreated())
                .andReturn();
        long openCampaignId = objectMapper.readTree(openRes.getResponse().getContentAsString()).get("id").asLong();

        String expiredPayload = objectMapper.writeValueAsString(Map.of(
                "title", "Past Orientation Feedback",
                "description", "Deadline already passed.",
                "departmentId", csDept.getId(),
                "categoryId", category.getId(),
                "feedbackTypeId", feedbackType.getId(),
                "dueAt", Instant.now().minus(1, ChronoUnit.DAYS).toString()
        ));
        MvcResult expRes = mockMvc.perform(post("/api/staff/campaigns")
                        .session(staffSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expiredPayload))
                .andExpect(status().isCreated())
                .andReturn();
        long expiredCampaignId = objectMapper.readTree(expRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Student sees open form as PENDING and expired form as EXPIRED
        MockHttpSession studentSession = login("asha.student@voicepoint.local", "StudentPass!23");
        MvcResult myCampaignsRes = mockMvc.perform(get("/api/campaigns/my").session(studentSession))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode list = objectMapper.readTree(myCampaignsRes.getResponse().getContentAsString());
        boolean sawPending = false;
        boolean sawExpired = false;
        for (JsonNode item : list) {
            if (item.get("campaignId").asLong() == openCampaignId && "PENDING".equals(item.get("status").asText())) {
                sawPending = true;
            }
            if (item.get("campaignId").asLong() == expiredCampaignId && "EXPIRED".equals(item.get("status").asText())) {
                sawExpired = true;
            }
        }
        assert sawPending : "Open campaign should be PENDING for student";
        assert sawExpired : "Past-due campaign should be EXPIRED for student";

        // 4. Student cannot submit to expired campaign
        mockMvc.perform(post("/api/campaigns/" + expiredCampaignId + "/submit")
                        .session(studentSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "description", "Trying to submit after the deadline has passed.",
                                "rating", 3
                        ))))
                .andExpect(status().isBadRequest());

        // 5. Staff checks class report (1 pending, 0 submitted) and sends reminder notification
        mockMvc.perform(get("/api/staff/campaigns/" + openCampaignId + "/report").session(staffSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.submittedCount").value(0))
                .andExpect(jsonPath("$.pendingCount").value(1));

        mockMvc.perform(post("/api/staff/campaigns/" + openCampaignId + "/notify-pending")
                        .session(staffSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifiedCount").value(1));

        // 6. Student submits open campaign; report updates to 1 submitted, 0 pending
        mockMvc.perform(post("/api/campaigns/" + openCampaignId + "/submit")
                        .session(studentSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "description", "Great pace and clear lab demonstrations.",
                                "rating", 5
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/staff/campaigns/" + openCampaignId + "/report").session(staffSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submittedCount").value(1))
                .andExpect(jsonPath("$.pendingCount").value(0));
    }
}
