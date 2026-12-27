package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.ApplicationService;
import com.careerconnect.service.ApplicationService.ApplicationDto;
import com.careerconnect.service.JobService;
import com.careerconnect.service.JobService.JobSummaryDto;
import com.careerconnect.service.RecruiterService;
import com.careerconnect.service.RecruiterService.CandidateCardDto;
import com.careerconnect.service.RecruiterService.RecruiterProfileDto;
import com.careerconnect.service.RecruiterService.UpdateRecruiterRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/recruiters")
@PreAuthorize("hasRole('RECRUITER')")
@Tag(name = "Recruiters", description = "Recruiter profile, posted jobs, applications & candidate search")
public class RecruiterController {

    private final RecruiterService recruiterService;
    private final JobService jobService;
    private final ApplicationService applicationService;

    public RecruiterController(
            RecruiterService recruiterService,
            JobService jobService,
            ApplicationService applicationService
    ) {
        this.recruiterService = recruiterService;
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    @GetMapping("/me/profile")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.getMyProfile(SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/me/profile")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> updateMyProfile(
            @Valid @RequestBody UpdateRecruiterRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Recruiter profile updated",
                recruiterService.updateMyProfile(SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/me/jobs")
    public ResponseEntity<ApiResponse<PagedResponse<JobSummaryDto>>> myJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getRecruiterJobs(
                SecurityUtils.getCurrentUserId(),
                PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "createdAt"))
        )));
    }

    @GetMapping("/me/applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> myApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getAllRecruiterApplications(
                SecurityUtils.getCurrentUserId(), PageRequest.of(page, Math.min(size, 50))
        )));
    }

    @GetMapping("/me/candidates")
    public ResponseEntity<ApiResponse<PagedResponse<CandidateCardDto>>> searchCandidates(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) BigDecimal minCgpa,
            @RequestParam(required = false) String degree,
            @RequestParam(required = false) Integer graduationYear,
            @RequestParam(required = false) Long skillId,
            @RequestParam(required = false) PlacementStatus placementStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.searchCandidates(
                SecurityUtils.getCurrentUserId(), query, minCgpa, degree, graduationYear,
                skillId, placementStatus,
                PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "cgpa"))
        )));
    }
}
