package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.AnalyticsService;
import com.careerconnect.service.AnalyticsService.AdminAnalyticsDto;
import com.careerconnect.service.AnalyticsService.PublicStatsDto;
import com.careerconnect.service.AnalyticsService.RecruiterAnalyticsDto;
import com.careerconnect.service.AnalyticsService.StudentAnalyticsDto;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Database-backed placement & recruitment analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<PublicStatsDto>> publicStats() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getPublicStats()));
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentAnalyticsDto>> studentStats() {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getStudentAnalytics(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/recruiter")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<ApiResponse<RecruiterAnalyticsDto>> recruiterStats() {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getRecruiterAnalytics(SecurityUtils.getCurrentUserId())));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminAnalyticsDto>> adminStats() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAdminAnalytics()));
    }
}
