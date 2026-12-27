package com.careerconnect.controller;

import com.careerconnect.dto.request.AuthActionRequests.ChangePasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.ForgotPasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.LogoutRequest;
import com.careerconnect.dto.request.AuthActionRequests.RefreshTokenRequest;
import com.careerconnect.dto.request.AuthActionRequests.ResetPasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.VerifyEmailRequest;
import com.careerconnect.dto.request.LoginRequest;
import com.careerconnect.dto.request.RegisterRecruiterRequest;
import com.careerconnect.dto.request.RegisterStudentRequest;
import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.AuthResponse;
import com.careerconnect.dto.response.UserResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, login, JWT rotation, logout, email verification & password recovery")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/student")
    @Operation(summary = "Register a new student account")
    public ResponseEntity<ApiResponse<AuthResponse>> registerStudent(
            @Valid @RequestBody RegisterStudentRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = authService.registerStudent(request, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Student account registered successfully", response));
    }

    @PostMapping("/register/recruiter")
    @Operation(summary = "Register a new recruiter account (pending admin verification)")
    public ResponseEntity<ApiResponse<AuthResponse>> registerRecruiter(
            @Valid @RequestBody RegisterRecruiterRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = authService.registerRecruiter(request, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Recruiter account registered. Pending admin verification.", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and obtain access & refresh tokens")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.login(request, httpRequest)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new JWT access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", authService.refreshToken(request, httpRequest)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token and blacklist active access token")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestBody(required = false) LogoutRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.logout(SecurityUtils.getCurrentUserId(), request, httpRequest);
        return ResponseEntity.ok(ApiResponse.message("Logged out successfully"));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile summary")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(SecurityUtils.getCurrentUserId())));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify email address using verification token")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.verifyEmail(request, httpRequest);
        return ResponseEntity.ok(ApiResponse.message("Email verified successfully"));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Resend email verification link")
    public ResponseEntity<ApiResponse<Void>> resendVerification(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        authService.resendVerification(request);
        return ResponseEntity.ok(ApiResponse.message("If the account exists and is unverified, a verification link has been sent"));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Initiate password reset workflow")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.forgotPassword(request, httpRequest);
        return ResponseEntity.ok(ApiResponse.message("If an account matches that email, a password reset link has been sent"));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Complete password reset using a valid token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.resetPassword(request, httpRequest);
        return ResponseEntity.ok(ApiResponse.message("Password reset successfully. Please log in with your new password."));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for the currently authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.changePassword(SecurityUtils.getCurrentUserId(), request, httpRequest);
        return ResponseEntity.ok(ApiResponse.message("Password updated successfully. Please sign in again on other devices."));
    }
}
