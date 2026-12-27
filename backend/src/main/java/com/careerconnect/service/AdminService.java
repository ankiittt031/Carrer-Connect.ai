package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.dto.response.UserResponse;
import com.careerconnect.entity.AuditLog;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.User;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.AuditLogRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.RefreshTokenRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.service.RecruiterService.RecruiterProfileDto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ApplicationRepository applicationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthService authService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AdminService(
            UserRepository userRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            ApplicationRepository applicationRepository,
            AuditLogRepository auditLogRepository,
            AuthService authService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.applicationRepository = applicationRepository;
        this.auditLogRepository = auditLogRepository;
        this.authService = authService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> listUsers(Role role, String query, Pageable pageable) {
        Page<UserResponse> page = userRepository.searchUsers(role, query, pageable)
                .map(authService::buildUserResponse);
        return PagedResponse.from(page);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public UserResponse updateUserStatus(UUID targetUserId, UUID adminUserId, UpdateUserStatusRequest req) {
        if (targetUserId.equals(adminUserId)) {
            throw new BadRequestException("You cannot suspend or disable your own admin account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        if (req.enabled() != null) user.setEnabled(req.enabled());
        if (req.suspended() != null) user.setSuspended(req.suspended());
        user = userRepository.save(user);

        if (!user.isEnabled() || user.isSuspended()) {
            refreshTokenRepository.revokeAllByUserId(user.getId());
        }

        auditService.record(admin, "USER_STATUS_UPDATED", "USER", user.getId().toString(),
                Map.of("enabled", user.isEnabled(), "suspended", user.isSuspended()), null);
        return authService.buildUserResponse(user);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RecruiterProfileDto> listPendingRecruiters(VerificationStatus status, Pageable pageable) {
        VerificationStatus effective = status != null ? status : VerificationStatus.PENDING;
        Page<RecruiterProfileDto> page = recruiterProfileRepository
                .findByVerificationStatus(effective, pageable)
                .map(RecruiterProfileDto::from);
        return PagedResponse.from(page);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public RecruiterProfileDto verifyRecruiter(UUID recruiterId, UUID adminUserId, VerifyRecruiterRequest req) {
        RecruiterProfile rp = recruiterProfileRepository.findById(recruiterId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        rp.setVerificationStatus(req.status());
        rp.setVerifiedBy(admin);
        rp.setVerifiedAt(Instant.now());
        rp.setRejectionReason(req.status() == VerificationStatus.REJECTED ? req.reason() : null);
        if (req.status() == VerificationStatus.VERIFIED) {
            rp.getCompany().setVerified(true);
        }
        rp = recruiterProfileRepository.save(rp);

        NotificationType notifType = req.status() == VerificationStatus.VERIFIED
                ? NotificationType.RECRUITER_VERIFIED
                : NotificationType.RECRUITER_REJECTED;
        String message = req.status() == VerificationStatus.VERIFIED
                ? "Your recruiter account for " + rp.getCompany().getName() + " has been verified. You can now publish jobs and search candidates."
                : "Your recruiter verification was rejected." + (req.reason() != null ? " Reason: " + req.reason() : "");

        notificationService.notify(
                rp.getUser(), notifType,
                "Recruiter Verification: " + req.status().name(),
                message, "/recruiter/dashboard"
        );
        auditService.record(admin, "RECRUITER_" + req.status().name(), "RECRUITER", rp.getId().toString(),
                Map.of("company", rp.getCompany().getName()), null);
        return RecruiterProfileDto.from(rp);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationSummaryRow> listApplications(ApplicationStatus status, String query, Pageable pageable) {
        return PagedResponse.from(applicationRepository.searchApplications(status, query, pageable)
                .map(a -> new ApplicationSummaryRow(
                        a.getId(), a.getJob().getTitle(), a.getJob().getCompany().getName(),
                        a.getStudent().getUser().getFullName(), a.getStudent().getUser().getEmail(),
                        a.getStatus(), a.isEligibilityPassed(), a.getEligibilityScore(), a.getAppliedAt()
                )));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogDto> listAuditLogs(String action, String entityType, String actorEmail, Pageable pageable) {
        return PagedResponse.from(auditLogRepository.searchLogs(action, entityType, actorEmail, pageable)
                .map(AuditLogDto::from));
    }

    public record UpdateUserStatusRequest(Boolean enabled, Boolean suspended) {}

    public record VerifyRecruiterRequest(
            @NotNull VerificationStatus status,
            @Size(max = 500) String reason
    ) {}

    public record ApplicationSummaryRow(
            UUID id, String jobTitle, String companyName, String studentName, String studentEmail,
            ApplicationStatus status, boolean eligibilityPassed, java.math.BigDecimal eligibilityScore, Instant appliedAt
    ) {}

    public record AuditLogDto(
            UUID id, String actorEmail, String actorRole, String action,
            String entityType, String entityId, String metadata, String ipAddress, Instant createdAt
    ) {
        public static AuditLogDto from(AuditLog a) {
            return new AuditLogDto(
                    a.getId(), a.getActorEmail(), a.getActorRole(), a.getAction(),
                    a.getEntityType(), a.getEntityId(), a.getMetadata(), a.getIpAddress(), a.getCreatedAt()
            );
        }
    }
}
