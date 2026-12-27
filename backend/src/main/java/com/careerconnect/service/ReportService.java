package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.ContentReport;
import com.careerconnect.entity.User;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.ReportStatus;
import com.careerconnect.enums.ReportTargetType;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ContentReportRepository;
import com.careerconnect.repository.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {

    private final ContentReportRepository reportRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ReportService(
            ContentReportRepository reportRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public ReportDto createReport(UUID reporterUserId, CreateReportRequest req) {
        User reporter = userRepository.findById(reporterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        ContentReport report = new ContentReport();
        report.setReporter(reporter);
        report.setTargetType(req.targetType());
        report.setTargetId(req.targetId());
        report.setReason(req.reason().trim());
        report.setDescription(req.description() != null ? req.description().trim() : null);
        report.setStatus(ReportStatus.OPEN);
        report = reportRepository.save(report);

        auditService.record(reporter, "CONTENT_REPORTED", req.targetType().name(),
                req.targetId().toString(), Map.of("reason", report.getReason()), null);
        return ReportDto.from(report);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReportDto> listReports(ReportStatus status, Pageable pageable) {
        Page<ReportDto> page = (status != null)
                ? reportRepository.findByStatusOrderByCreatedAtDesc(status, pageable).map(ReportDto::from)
                : reportRepository.findAllByOrderByCreatedAtDesc(pageable).map(ReportDto::from);
        return PagedResponse.from(page);
    }

    @Transactional
    public ReportDto resolveReport(UUID reportId, UUID adminUserId, ResolveReportRequest req) {
        ContentReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        report.setStatus(req.status());
        report.setResolvedBy(admin);
        report.setResolutionNote(req.resolutionNote() != null ? req.resolutionNote().trim() : null);
        if (req.status() == ReportStatus.RESOLVED || req.status() == ReportStatus.DISMISSED) {
            report.setResolvedAt(Instant.now());
        }
        report = reportRepository.save(report);

        notificationService.notify(
                report.getReporter(), NotificationType.REPORT_UPDATED,
                "Report " + req.status().name().toLowerCase(),
                "Your report (" + report.getReason() + ") has been marked " + req.status().name() + ".",
                null
        );
        auditService.record(admin, "REPORT_MODERATED", "CONTENT_REPORT", report.getId().toString(),
                Map.of("status", req.status().name()), null);
        return ReportDto.from(report);
    }

    public record CreateReportRequest(
            @NotNull ReportTargetType targetType,
            @NotNull UUID targetId,
            @NotBlank @Size(max = 150) String reason,
            @Size(max = 2000) String description
    ) {}

    public record ResolveReportRequest(
            @NotNull ReportStatus status,
            @Size(max = 500) String resolutionNote
    ) {}

    public record ReportDto(
            UUID id, UUID reporterId, String reporterName, String reporterEmail,
            ReportTargetType targetType, UUID targetId, String reason, String description,
            ReportStatus status, String resolvedByName, String resolutionNote,
            Instant createdAt, Instant resolvedAt
    ) {
        public static ReportDto from(ContentReport r) {
            return new ReportDto(
                    r.getId(), r.getReporter().getId(), r.getReporter().getFullName(), r.getReporter().getEmail(),
                    r.getTargetType(), r.getTargetId(), r.getReason(), r.getDescription(), r.getStatus(),
                    r.getResolvedBy() != null ? r.getResolvedBy().getFullName() : null,
                    r.getResolutionNote(), r.getCreatedAt(), r.getResolvedAt()
            );
        }
    }
}
