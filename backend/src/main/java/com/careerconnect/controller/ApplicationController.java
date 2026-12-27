package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.ApplicationService;
import com.careerconnect.service.ApplicationService.ApplicationDto;
import com.careerconnect.service.ApplicationService.StatusHistoryDto;
import com.careerconnect.service.ApplicationService.UpdateNotesRequest;
import com.careerconnect.service.ApplicationService.UpdateStatusRequest;
import com.careerconnect.service.InterviewService;
import com.careerconnect.service.InterviewService.InterviewDto;
import com.careerconnect.service.InterviewService.ScheduleInterviewRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@Tag(name = "Applications", description = "Application lifecycle, history, withdrawal, notes & interview scheduling")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final InterviewService interviewService;

    public ApplicationController(ApplicationService applicationService, InterviewService interviewService) {
        this.applicationService = applicationService;
        this.interviewService = interviewService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> myApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getMyApplications(
                SecurityUtils.getCurrentUserId(), PageRequest.of(page, Math.min(size, 50)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApplicationDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getById(id, SecurityUtils.getCurrentPrincipal())));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<StatusHistoryDto>>> getHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getHistory(id, SecurityUtils.getCurrentPrincipal())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationDto>> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Application status updated",
                applicationService.updateStatus(id, req, SecurityUtils.getCurrentPrincipal())));
    }

    @PatchMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ApplicationDto>> updateNotes(
            @PathVariable UUID id, @Valid @RequestBody UpdateNotesRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Notes saved",
                applicationService.updateNotes(id, req.notes(), SecurityUtils.getCurrentPrincipal())));
    }

    @PatchMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ApplicationDto>> withdraw(
            @PathVariable UUID id, @RequestBody(required = false) WithdrawRequest req
    ) {
        String reason = req != null ? req.reason() : null;
        return ResponseEntity.ok(ApiResponse.ok("Application withdrawn",
                applicationService.withdraw(id, SecurityUtils.getCurrentUserId(), reason)));
    }

    @PostMapping("/{id}/interviews")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InterviewDto>> scheduleInterview(
            @PathVariable UUID id, @Valid @RequestBody ScheduleInterviewRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview scheduled",
                        interviewService.schedule(id, req, SecurityUtils.getCurrentPrincipal())));
    }

    @GetMapping("/{id}/interviews")
    public ResponseEntity<ApiResponse<List<InterviewDto>>> listInterviews(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                interviewService.getForApplication(id, SecurityUtils.getCurrentPrincipal())));
    }

    public record WithdrawRequest(String reason) {}
}
