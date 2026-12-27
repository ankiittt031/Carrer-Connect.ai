package com.careerconnect.service;

import com.careerconnect.config.AppProperties;
import com.careerconnect.dto.request.AuthActionRequests.ChangePasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.ForgotPasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.LogoutRequest;
import com.careerconnect.dto.request.AuthActionRequests.RefreshTokenRequest;
import com.careerconnect.dto.request.AuthActionRequests.ResetPasswordRequest;
import com.careerconnect.dto.request.AuthActionRequests.VerifyEmailRequest;
import com.careerconnect.dto.request.LoginRequest;
import com.careerconnect.dto.request.RegisterRecruiterRequest;
import com.careerconnect.dto.request.RegisterStudentRequest;
import com.careerconnect.dto.response.AuthResponse;
import com.careerconnect.dto.response.UserResponse;
import com.careerconnect.entity.Company;
import com.careerconnect.entity.PasswordResetToken;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.RefreshToken;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.User;
import com.careerconnect.entity.VerificationToken;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ConflictException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.exception.UnauthorizedException;
import com.careerconnect.repository.CompanyRepository;
import com.careerconnect.repository.PasswordResetTokenRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.RefreshTokenRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.repository.VerificationTokenRepository;
import com.careerconnect.security.JwtAuthenticationFilter;
import com.careerconnect.security.JwtService;
import com.careerconnect.security.TokenBlacklistService;
import com.careerconnect.util.SlugUtil;
import com.careerconnect.util.StringUtil;
import com.careerconnect.util.TokenHashUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CompanyRepository companyRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final EmailService emailService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    public AuthService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            CompanyRepository companyRepository,
            RefreshTokenRepository refreshTokenRepository,
            VerificationTokenRepository verificationTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            TokenBlacklistService tokenBlacklistService,
            EmailService emailService,
            AuditService auditService,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.companyRepository = companyRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.emailService = emailService;
        this.auditService = auditService;
        this.appProperties = appProperties;
    }

    @Transactional
    public AuthResponse registerStudent(RegisterStudentRequest request, HttpServletRequest httpRequest) {
        String email = request.email().toLowerCase().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (request.rollNumber() != null && !request.rollNumber().isBlank()
                && studentProfileRepository.existsByRollNumberIgnoreCase(request.rollNumber().trim())) {
            throw new ConflictException("A student profile with this roll number already exists");
        }

        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName(), Role.STUDENT);
        user = userRepository.save(user);

        StudentProfile profile = new StudentProfile(user);
        profile.setRollNumber(StringUtil.blankToNull(request.rollNumber()));
        profile.setUniversity(StringUtil.blankToNull(request.university()));
        profile.setDegree(StringUtil.blankToNull(request.degree()));
        profile.setBranch(StringUtil.blankToNull(request.branch()));
        profile.setGraduationYear(request.graduationYear());
        profile.setCgpa(request.cgpa());
        studentProfileRepository.save(profile);

        issueVerificationToken(user);
        auditService.record(user, "USER_REGISTERED_STUDENT", "USER", user.getId().toString(),
                Map.of("email", user.getEmail()), httpRequest);

        return issueTokens(user, httpRequest);
    }

    @Transactional
    public AuthResponse registerRecruiter(RegisterRecruiterRequest request, HttpServletRequest httpRequest) {
        String email = request.email().toLowerCase().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName(), Role.RECRUITER);
        user = userRepository.save(user);

        String companyName = request.companyName().trim();
        Company company = companyRepository.findByNameIgnoreCase(companyName)
                .orElseGet(() -> {
                    Company c = new Company(companyName, generateUniqueCompanySlug(companyName));
                    c.setIndustry(StringUtil.blankToNull(request.industry()));
                    c.setWebsite(StringUtil.blankToNull(request.companyWebsite()));
                    c.setVerified(false);
                    return companyRepository.save(c);
                });

        RecruiterProfile profile = new RecruiterProfile(user, company);
        profile.setDesignation(StringUtil.blankToNull(request.designation()));
        profile.setVerificationStatus(VerificationStatus.PENDING);
        recruiterProfileRepository.save(profile);

        issueVerificationToken(user);
        auditService.record(user, "USER_REGISTERED_RECRUITER", "USER", user.getId().toString(),
                Map.of("email", user.getEmail(), "company", company.getName()), httpRequest);

        return issueTokens(user, httpRequest);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String email = request.email().toLowerCase().trim();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        auditService.record(user, "USER_LOGIN", "USER", user.getId().toString(), Map.of(), httpRequest);
        return issueTokens(user, httpRequest);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request, HttpServletRequest httpRequest) {
        String tokenHash = TokenHashUtil.sha256Hex(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (existing.isRevoked() || existing.isExpired()) {
            throw new UnauthorizedException("Refresh token has expired or been revoked");
        }

        User user = existing.getUser();
        if (!user.isEnabled() || user.isSuspended()) {
            throw new UnauthorizedException("Account is disabled or suspended");
        }

        // Rotate refresh token
        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokens(user, httpRequest);
    }

    @Transactional
    public void logout(UUID userId, LogoutRequest request, HttpServletRequest httpRequest) {
        String accessToken = JwtAuthenticationFilter.extractBearerToken(httpRequest);
        if (accessToken != null) {
            try {
                String jti = jwtService.extractJti(accessToken);
                Instant expiration = jwtService.extractExpiration(accessToken);
                Duration ttl = Duration.between(Instant.now(), expiration);
                tokenBlacklistService.blacklist(jti, ttl);
            } catch (JwtException ignored) {
                // Token already invalid/expired; proceed with refresh revocation.
            }
        }

        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String hash = TokenHashUtil.sha256Hex(request.refreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                if (rt.getUser().getId().equals(userId)) {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                }
            });
        } else {
            refreshTokenRepository.revokeAllByUserId(userId);
        }

        userRepository.findById(userId).ifPresent(user ->
                auditService.record(user, "USER_LOGOUT", "USER", user.getId().toString(), Map.of(), httpRequest));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildUserResponse(user);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request, HttpServletRequest httpRequest) {
        String hash = TokenHashUtil.sha256Hex(request.token().trim());
        VerificationToken token = verificationTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid verification token"));
        if (!token.isValid()) {
            throw new BadRequestException("Verification token has expired or has already been used");
        }
        token.setUsedAt(Instant.now());
        verificationTokenRepository.save(token);

        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);

        auditService.record(user, "EMAIL_VERIFIED", "USER", user.getId().toString(), Map.of(), httpRequest);
    }

    @Transactional
    public void resendVerification(ForgotPasswordRequest request) {
        userRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(user -> !user.isEmailVerified())
                .ifPresent(this::issueVerificationToken);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request, HttpServletRequest httpRequest) {
        // Always return neutral response to prevent email enumeration
        userRepository.findByEmailIgnoreCase(request.email().trim()).ifPresent(user -> {
            String rawToken = TokenHashUtil.generateOpaqueToken(32);
            String tokenHash = TokenHashUtil.sha256Hex(rawToken);
            PasswordResetToken resetToken = new PasswordResetToken(
                    user, tokenHash, Instant.now().plus(Duration.ofHours(1)));
            passwordResetTokenRepository.save(resetToken);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), rawToken);
            auditService.record(user, "PASSWORD_RESET_REQUESTED", "USER", user.getId().toString(), Map.of(), httpRequest);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request, HttpServletRequest httpRequest) {
        String hash = TokenHashUtil.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid password reset token"));
        if (!resetToken.isValid()) {
            throw new BadRequestException("Password reset token has expired or has already been used");
        }
        resetToken.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(resetToken);

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Invalidate existing refresh tokens after password change
        refreshTokenRepository.revokeAllByUserId(user.getId());
        auditService.record(user, "PASSWORD_RESET_COMPLETED", "USER", user.getId().toString(), Map.of(), httpRequest);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request, HttpServletRequest httpRequest) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
        auditService.record(user, "PASSWORD_CHANGED", "USER", user.getId().toString(), Map.of(), httpRequest);
    }

    private AuthResponse issueTokens(User user, HttpServletRequest httpRequest) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = TokenHashUtil.generateOpaqueToken(48);
        String refreshHash = TokenHashUtil.sha256Hex(rawRefreshToken);

        String deviceInfo = httpRequest != null ? httpRequest.getHeader("User-Agent") : null;
        if (deviceInfo != null && deviceInfo.length() > 255) {
            deviceInfo = deviceInfo.substring(0, 255);
        }

        RefreshToken stored = new RefreshToken(
                user,
                refreshHash,
                Instant.now().plusMillis(appProperties.getJwt().getRefreshTokenExpirationMs()),
                deviceInfo
        );
        refreshTokenRepository.save(stored);

        return AuthResponse.bearer(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                buildUserResponse(user)
        );
    }

    private void issueVerificationToken(User user) {
        String rawToken = TokenHashUtil.generateOpaqueToken(32);
        String hash = TokenHashUtil.sha256Hex(rawToken);
        VerificationToken token = new VerificationToken(user, hash, Instant.now().plus(Duration.ofHours(24)));
        verificationTokenRepository.save(token);
        emailService.sendVerificationEmail(user.getEmail(), user.getFullName(), rawToken);
    }

    public UserResponse buildUserResponse(User user) {
        UUID profileId = null;
        UUID companyId = null;
        String companyName = null;
        VerificationStatus recruiterStatus = null;

        if (user.getRole() == Role.STUDENT) {
            profileId = studentProfileRepository.findByUserId(user.getId())
                    .map(StudentProfile::getId)
                    .orElse(null);
        } else if (user.getRole() == Role.RECRUITER) {
            RecruiterProfile rp = recruiterProfileRepository.findByUserId(user.getId()).orElse(null);
            if (rp != null) {
                profileId = rp.getId();
                companyId = rp.getCompany().getId();
                companyName = rp.getCompany().getName();
                recruiterStatus = rp.getVerificationStatus();
            }
        }

        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isEnabled(),
                user.isEmailVerified(),
                user.isSuspended(),
                profileId,
                companyId,
                companyName,
                recruiterStatus,
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }

    private String generateUniqueCompanySlug(String name) {
        String base = SlugUtil.toSlug(name);
        if (!companyRepository.existsBySlug(base)) {
            return base;
        }
        return SlugUtil.toUniqueSlug(name);
    }
}
