package com.careerconnect.integration;

import com.careerconnect.dto.request.AuthActionRequests.ChangePasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.RefreshTokenRequest;
import com.careerconnect.dto.request.RegisterRecruiterRequest;
import com.careerconnect.dto.request.RegisterStudentRequest;
import com.careerconnect.entity.User;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.enums.WorkMode;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.service.AdminService.VerifyRecruiterRequest;
import com.careerconnect.service.JobService.JobRequest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityHardeningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void actuatorHealthIsUpAndSecurityHeadersPresent() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void enforcesDraftJobVisibilityStudentPiiPrivacyAndSafeUrls() throws Exception {
        User admin = new User("sec-admin@uni.edu", passwordEncoder.encode("Admin@1234"), "Sec Admin", Role.ADMIN);
        admin.setEmailVerified(true);
        userRepository.save(admin);
        String adminToken = login("sec-admin@uni.edu", "Admin@1234");

        // Register & verify recruiter
        MvcResult recReg = mockMvc.perform(post("/api/v1/auth/register/recruiter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRecruiterRequest(
                                "R1", "r1@sec.dev", "StrongPass@123", "SecCorp", "Security", "https://seccorp.dev", "HR"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode recNode = objectMapper.readTree(recReg.getResponse().getContentAsString()).path("data");
        String recToken = recNode.path("accessToken").asText();
        String recId = recNode.path("user").path("profileId").asText();

        mockMvc.perform(patch("/api/v1/admin/recruiters/" + recId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyRecruiterRequest(VerificationStatus.VERIFIED, null))))
                .andExpect(status().isOk());

        // Create DRAFT job
        JobRequest draftReq = new JobRequest(
                "Secret Draft Role", "Internal draft", null, "Remote", WorkMode.REMOTE, JobType.FULL_TIME,
                new BigDecimal("1000000"), new BigDecimal("1500000"), "INR",
                BigDecimal.ZERO, 0, null, null, BigDecimal.ZERO, 1,
                JobStatus.DRAFT, Instant.now().plus(Duration.ofDays(30)), List.of()
        );
        MvcResult draftRes = mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + recToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();
        String draftJobId = objectMapper.readTree(draftRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Register student (has NOT applied to recruiter)
        MvcResult stuReg = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterStudentRequest(
                                "Private Student", "priv@uni.edu", "StrongPass@123", "CS-PRIV",
                                "NIT", "B.Tech", "CSE", 2026, new BigDecimal("8.20")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode stuNode = objectMapper.readTree(stuReg.getResponse().getContentAsString()).path("data");
        String stuToken = stuNode.path("accessToken").asText();
        String stuRefresh = stuNode.path("refreshToken").asText();
        String stuProfileId = stuNode.path("user").path("profileId").asText();

        // Anonymous & student cannot read DRAFT job -> 404
        mockMvc.perform(get("/api/v1/jobs/" + draftJobId)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/jobs/" + draftJobId).header("Authorization", "Bearer " + stuToken))
                .andExpect(status().isNotFound());
        // Owner & admin CAN read DRAFT job -> 200
        mockMvc.perform(get("/api/v1/jobs/" + draftJobId).header("Authorization", "Bearer " + recToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/jobs").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(get("/api/v1/admin/jobs").header("Authorization", "Bearer " + recToken))
                .andExpect(status().isForbidden());

        // Non-applicant recruiter CANNOT view student's private full profile -> 403
        mockMvc.perform(get("/api/v1/students/" + stuProfileId)
                        .header("Authorization", "Bearer " + recToken))
                .andExpect(status().isForbidden());

        // javascript: URI rejected by @SafeHttpUrl validation -> 400
        mockMvc.perform(put("/api/v1/students/me/profile")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("githubUrl", "javascript:alert(1)"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.githubUrl").exists());

        // Change password rejects wrong current password, updates valid one, revokes refresh token
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePasswordRequest("WrongPass!", "NewStrong@456"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePasswordRequest("StrongPass@123", "NewStrong@456"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(stuRefresh))))
                .andExpect(status().isUnauthorized());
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
