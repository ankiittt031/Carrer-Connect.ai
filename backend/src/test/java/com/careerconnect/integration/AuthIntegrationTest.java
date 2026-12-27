package com.careerconnect.integration;

import com.careerconnect.dto.request.AuthActionRequests.ForgotPasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.LogoutRequest;
import com.careerconnect.dto.request.AuthActionRequests.RefreshTokenRequest;
import com.careerconnect.dto.request.LoginRequest;
import com.careerconnect.dto.request.RegisterRecruiterRequest;
import com.careerconnect.dto.request.RegisterStudentRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void studentFullAuthenticationLifecycleWorks() throws Exception {
        RegisterStudentRequest reg = new RegisterStudentRequest(
                "Ananya Verma",
                "ananya.verma@uni.edu",
                "StrongPass@123",
                "CS2026-101",
                "IIT Delhi",
                "B.Tech",
                "Computer Science",
                2026,
                new BigDecimal("8.75")
        );

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.user.email").value("ananya.verma@uni.edu"))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String accessToken = regJson.path("data").path("accessToken").asText();
        String refreshToken = regJson.path("data").path("refreshToken").asText();

        // Duplicate email must be rejected with 409
        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isConflict());

        // /me without token -> 401
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        // /me with token -> 200
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Ananya Verma"));

        // Rotate refresh token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode refreshJson = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String newAccessToken = refreshJson.path("data").path("accessToken").asText();
        String newRefreshToken = refreshJson.path("data").path("refreshToken").asText();
        assertThat(newRefreshToken).isNotEqualTo(refreshToken);

        // Old refresh token is revoked -> 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        // Student cannot access /api/v1/admin/** -> 403
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isForbidden());

        // Logout blacklists current access token and revokes refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + newAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LogoutRequest(newRefreshToken))))
                .andExpect(status().isOk());

        // Blacklisted access token -> 401
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isUnauthorized());

        // Login again with valid credentials -> 200
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ananya.verma@uni.edu", "StrongPass@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // Login with wrong password -> 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ananya.verma@uni.edu", "WrongPass!"))))
                .andExpect(status().isUnauthorized());

        // Forgot password always responds 200 neutrally
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("nobody@example.com"))))
                .andExpect(status().isOk());
    }

    @Test
    void recruiterRegistrationStartsPending() throws Exception {
        RegisterRecruiterRequest req = new RegisterRecruiterRequest(
                "Rohan Mehta",
                "rohan@stripe-demo.com",
                "StrongPass@123",
                "Stripe Demo Labs",
                "Fintech",
                "https://stripe.example.com",
                "Technical Recruiter"
        );

        mockMvc.perform(post("/api/v1/auth/register/recruiter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("RECRUITER"))
                .andExpect(jsonPath("$.data.user.recruiterVerificationStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.user.companyName").value("Stripe Demo Labs"));
    }

    @Test
    void validationRejectsWeakInputs() throws Exception {
        RegisterStudentRequest invalid = new RegisterStudentRequest(
                "A", "not-an-email", "short", null, null, null, null, 1990, new BigDecimal("12.0")
        );

        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.cgpa").exists());
    }
}
