package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.WorkMode;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.ApplicationService;
import com.careerconnect.service.ApplicationService.ApplicationDto;
import com.careerconnect.service.ApplicationService.ApplyRequest;
import com.careerconnect.service.JobService;
import com.careerconnect.service.JobService.JobDetailDto;
import com.careerconnect.service.JobService.JobRequest;
import com.careerconnect.service.JobService.JobSummaryDto;
import com.careerconnect.service.eligibility.EligibilityEvaluation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs")
@Tag(name = "Jobs", description = "Job postings, advanced search, filtering, bookmarking, eligibility & applications")
public class JobController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "salaryMax", "salaryMin", "title", "applicationDeadline", "viewsCount");

    private final JobService jobService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService, ApplicationService applicationService) {
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<JobSummaryDto>>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) JobType jobType,
            @RequestParam(required = false) BigDecimal salaryMin,
            @RequestParam(required = false) BigDecimal experienceMax,
            @RequestParam(required = false) List<Long> skillIds,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return ResponseEntity.ok(ApiResponse.ok(jobService.searchJobs(
                query, location, workMode, jobType, salaryMin, experienceMax, skillIds, status,
                PageRequest.of(page, Math.min(size, 50), Sort.by(dir, safeSort)),
                SecurityUtils.getCurrentPrincipalOptional().orElse(null)
        )));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobDetailDto>> getDetail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobDetail(
                id, SecurityUtils.getCurrentPrincipalOptional().orElse(null))));
    }

    @GetMapping("/{id}/eligibility")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EligibilityEvaluation>> checkEligibility(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.checkEligibility(id, SecurityUtils.getCurrentUserId())));
    }

    @PostMapping
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<JobDetailDto>> create(@Valid @RequestBody JobRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job posting created", jobService.createJob(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobDetailDto>> update(
            @PathVariable UUID id, @Valid @RequestBody JobRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Job posting updated",
                jobService.updateJob(id, req, SecurityUtils.getCurrentPrincipal())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobDetailDto>> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateJobStatusRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Job status updated",
                jobService.updateStatus(id, req.status(), SecurityUtils.getCurrentPrincipal())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        jobService.deleteJob(id, SecurityUtils.getCurrentPrincipal());
        return ResponseEntity.ok(ApiResponse.message("Job posting deleted"));
    }

    @PostMapping("/{id}/bookmark")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> bookmark(@PathVariable UUID id) {
        jobService.bookmarkJob(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.message("Job bookmarked"));
    }

    @DeleteMapping("/{id}/bookmark")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> removeBookmark(@PathVariable UUID id) {
        jobService.removeBookmark(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.message("Bookmark removed"));
    }

    @PostMapping("/{id}/apply")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ApplicationDto>> apply(
            @PathVariable UUID id, @RequestBody(required = false) @Valid ApplyRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted successfully",
                        applicationService.apply(id, SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/{id}/applications")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> getApplications(
            @PathVariable UUID id,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getApplicantsForJob(
                id, status, SecurityUtils.getCurrentPrincipal(), PageRequest.of(page, Math.min(size, 50)))));
    }

    public record UpdateJobStatusRequest(@NotNull JobStatus status) {}
}
