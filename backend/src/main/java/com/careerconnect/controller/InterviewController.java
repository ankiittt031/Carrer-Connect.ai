package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.InterviewService;
import com.careerconnect.service.InterviewService.InterviewDto;
import com.careerconnect.service.InterviewService.UpdateInterviewRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/interviews")
@Tag(name = "Interviews", description = "Interview schedules, feedback, and status updates")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<InterviewDto>>> myInterviews() {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getMyInterviews(SecurityUtils.getCurrentPrincipal())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ResponseEntity<ApiResponse<InterviewDto>> update(
            @PathVariable UUID id, @Valid @RequestBody UpdateInterviewRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Interview updated",
                interviewService.update(id, req, SecurityUtils.getCurrentPrincipal())));
    }
}
