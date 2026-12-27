package com.careerconnect.integration;

import com.careerconnect.dto.request.RegisterRecruiterRequest;
import com.careerconnect.dto.request.RegisterStudentRequest;
import com.careerconnect.entity.Skill;
import com.careerconnect.entity.User;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.InterviewType;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.Proficiency;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.enums.WorkMode;
import com.careerconnect.repository.SkillRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.service.AdminService.VerifyRecruiterRequest;
import com.careerconnect.service.ApplicationService.ApplyRequest;
import com.careerconnect.service.ApplicationService.UpdateStatusRequest;
import com.careerconnect.service.InterviewService.ScheduleInterviewRequest;
import com.careerconnect.service.JobService.JobRequest;
import com.careerconnect.service.JobService.RequiredSkillInput;
import com.careerconnect.service.StudentProfileService.StudentSkillRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlacementWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void fullEndToEndPlacementLifecycleWorks() throws Exception {
        // Seed skill & admin
        Skill javaSkill = skillRepository.save(new Skill("Java", "java", "BACKEND"));
        User admin = new User("cell-admin@uni.edu", passwordEncoder.encode("Admin@1234"), "Placement Admin", Role.ADMIN);
        admin.setEmailVerified(true);
        userRepository.save(admin);

        // 1. Admin login
        String adminToken = login("cell-admin@uni.edu", "Admin@1234");

        // 2. Register Recruiter (starts PENDING -> cannot post jobs)
        MvcResult recReg = mockMvc.perform(post("/api/v1/auth/register/recruiter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRecruiterRequest(
                                "Maya Nair", "maya@acme.dev", "StrongPass@123", "Acme Systems", "SaaS", "https://acme.dev", "Lead Recruiter"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode recJson = objectMapper.readTree(recReg.getResponse().getContentAsString());
        String recToken = recJson.path("data").path("accessToken").asText();
        String recProfileId = recJson.path("data").path("user").path("profileId").asText();

        JobRequest jobReq = new JobRequest(
                "Java Platform Engineer",
                "Build Spring Boot APIs and distributed services.",
                "Own REST API design and tests.",
                "Bengaluru",
                WorkMode.HYBRID,
                JobType.FULL_TIME,
                new BigDecimal("1400000"),
                new BigDecimal("2000000"),
                "INR",
                new BigDecimal("7.50"),
                0,
                "B.Tech",
                "2026",
                BigDecimal.ZERO,
                3,
                JobStatus.ACTIVE,
                Instant.now().plus(Duration.ofDays(30)),
                List.of(new RequiredSkillInput(javaSkill.getId(), true, Proficiency.INTERMEDIATE))
        );

        // Unverified recruiter blocked from posting
        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isForbidden());

        // 3. Admin verifies recruiter
        mockMvc.perform(patch("/api/v1/admin/recruiters/" + recProfileId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyRecruiterRequest(VerificationStatus.VERIFIED, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        // 4. Verified recruiter posts job
        MvcResult jobRes = mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isCreated())
                .andReturn();
        String jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // 5. Register Student (matches CGPA/degree/year but missing Java skill yet)
        MvcResult stuReg = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterStudentRequest(
                                "Siddharth Rao", "sid@uni.edu", "StrongPass@123", "CS26-999",
                                "NIT", "B.Tech", "CSE", 2026, new BigDecimal("8.50")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String stuToken = objectMapper.readTree(stuReg.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        // Check eligibility before adding Java skill -> false
        mockMvc.perform(get("/api/v1/jobs/" + jobId + "/eligibility")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eligible").value(false));

        // Add Java skill (ADVANCED)
        mockMvc.perform(post("/api/v1/students/me/skills")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StudentSkillRequest(
                                javaSkill.getId(), Proficiency.ADVANCED, new BigDecimal("2.0")
                        ))))
                .andExpect(status().isOk());

        // Check eligibility again -> true (100%)
        mockMvc.perform(get("/api/v1/jobs/" + jobId + "/eligibility")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eligible").value(true))
                .andExpect(jsonPath("$.data.score").value(100.0));

        // 6. Apply to job -> 201
        MvcResult appRes = mockMvc.perform(post("/api/v1/jobs/" + jobId + "/apply")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApplyRequest(null, "Excited to contribute!", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andReturn();
        String appId = objectMapper.readTree(appRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Duplicate apply blocked -> 409
        mockMvc.perform(post("/api/v1/jobs/" + jobId + "/apply")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ApplyRequest(null, "Retry", false))))
                .andExpect(status().isConflict());

        // 7. Recruiter shortlists & schedules interview & selects
        mockMvc.perform(patch("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusRequest(ApplicationStatus.SHORTLISTED, "Strong Java profile"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHORTLISTED"));

        mockMvc.perform(post("/api/v1/applications/" + appId + "/interviews")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ScheduleInterviewRequest(
                                "Technical Round 1", 1, InterviewType.TECHNICAL,
                                Instant.now().plus(Duration.ofDays(2)), 45, "https://meet.example.com/1", null
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusRequest(ApplicationStatus.SELECTED, "Offer extended"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SELECTED"));

        // Verify full history timeline (4 events: APPLIED -> SHORTLISTED -> INTERVIEW_SCHEDULED -> SELECTED)
        mockMvc.perform(get("/api/v1/applications/" + appId + "/history")
                        .header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        // Verify real database admin analytics reflects selection
        mockMvc.perform(get("/api/v1/analytics/admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudents").value(1))
                .andExpect(jsonPath("$.data.placedStudents").value(1))
                .andExpect(jsonPath("$.data.selectedApplications").value(1));
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
