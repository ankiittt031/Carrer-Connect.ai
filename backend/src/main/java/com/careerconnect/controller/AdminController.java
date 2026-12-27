package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.dto.response.UserResponse;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.ReportStatus;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.AdminService;
import com.careerconnect.service.AdminService.ApplicationSummaryRow;
import com.careerconnect.service.AdminService.AuditLogDto;
import com.careerconnect.service.AdminService.UpdateUserStatusRequest;
import com.careerconnect.service.AdminService.VerifyRecruiterRequest;
import com.careerconnect.service.CompanyService;
import com.careerconnect.service.CompanyService.CompanyDto;
import com.careerconnect.service.JobService;
import com.careerconnect.service.JobService.JobSummaryDto;
import com.careerconnect.service.RecruiterService.RecruiterProfileDto;
import com.careerconnect.service.ReportService;
import com.careerconnect.service.ReportService.ReportDto;
import com.careerconnect.service.ReportService.ResolveReportRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Platform administration, recruiter verification, moderation & audit logs")
public class AdminController {

    private final AdminService adminService;
    private final CompanyService companyService;
    private final ReportService reportService;
    private final JobService jobService;

    public AdminController(
            AdminService adminService,
            CompanyService companyService,
            ReportService reportService,
            JobService jobService
    ) {
        this.adminService = adminService;
        this.companyService = companyService;
        this.reportService = reportService;
        this.jobService = jobService;
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(
                role, query, PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "createdAt")))));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateUserStatusRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                adminService.updateUserStatus(id, SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/recruiters")
    public ResponseEntity<ApiResponse<PagedResponse<RecruiterProfileDto>>> listRecruiters(
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listPendingRecruiters(
                status, PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "createdAt")))));
    }

    @PatchMapping("/recruiters/{id}/verify")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> verifyRecruiter(
            @PathVariable UUID id, @Valid @RequestBody VerifyRecruiterRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Recruiter verification updated",
                adminService.verifyRecruiter(id, SecurityUtils.getCurrentUserId(), req)));
    }

    @PatchMapping("/companies/{id}/verify")
    public ResponseEntity<ApiResponse<CompanyDto>> verifyCompany(
            @PathVariable UUID id, @RequestParam boolean verified
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Company verification updated",
                companyService.setVerified(id, verified)));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<PagedResponse<JobSummaryDto>>> listJobs(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllJobsForAdmin(
                status, query, PageRequest.of(page, Math.min(size, 50)))));
    }

    @GetMapping("/applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationSummaryRow>>> listApplications(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listApplications(
                status, query, PageRequest.of(page, Math.min(size, 50)))));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<PagedResponse<ReportDto>>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.listReports(
                status, PageRequest.of(page, Math.min(size, 50)))));
    }

    @PatchMapping("/reports/{id}")
    public ResponseEntity<ApiResponse<ReportDto>> resolveReport(
            @PathVariable UUID id, @Valid @RequestBody ResolveReportRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Report updated",
                reportService.resolveReport(id, SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLogDto>>> auditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String actorEmail,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAuditLogs(
                action, entityType, actorEmail, PageRequest.of(page, Math.min(size, 100)))));
    }
}
