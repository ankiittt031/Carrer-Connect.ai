package com.careerconnect.controller;

import com.careerconnect.dto.response.ApiResponse;
import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.security.SecurityUtils;
import com.careerconnect.service.JobService;
import com.careerconnect.service.JobService.JobSummaryDto;
import com.careerconnect.service.StudentProfileService;
import com.careerconnect.service.StudentProfileService.EducationDto;
import com.careerconnect.service.StudentProfileService.EducationRequest;
import com.careerconnect.service.StudentProfileService.ExperienceDto;
import com.careerconnect.service.StudentProfileService.ExperienceRequest;
import com.careerconnect.service.StudentProfileService.ProjectDto;
import com.careerconnect.service.StudentProfileService.ProjectRequest;
import com.careerconnect.service.StudentProfileService.StudentProfileResponse;
import com.careerconnect.service.StudentProfileService.StudentSkillDto;
import com.careerconnect.service.StudentProfileService.StudentSkillRequest;
import com.careerconnect.service.StudentProfileService.UpdateStudentProfileRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/students")
@Tag(name = "Students", description = "Student profiles, education, experience, portfolio projects, skills & bookmarks")
public class StudentController {

    private final StudentProfileService studentProfileService;
    private final JobService jobService;

    public StudentController(StudentProfileService studentProfileService, JobService jobService) {
        this.studentProfileService = studentProfileService;
        this.jobService = jobService;
    }

    @GetMapping("/me/profile")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(studentProfileService.getMyProfile(SecurityUtils.getCurrentUserId())));
    }

    @PutMapping("/me/profile")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> updateMyProfile(
            @Valid @RequestBody UpdateStudentProfileRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated",
                studentProfileService.updateProfile(SecurityUtils.getCurrentUserId(), req)));
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<ApiResponse<StudentProfileResponse>> getProfile(@PathVariable UUID studentId) {
        return ResponseEntity.ok(ApiResponse.ok(
                studentProfileService.getProfileForViewer(studentId, SecurityUtils.getCurrentPrincipal())));
    }

    // Educations
    @PostMapping("/me/educations")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EducationDto>> addEducation(@Valid @RequestBody EducationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Education added", studentProfileService.addEducation(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/me/educations/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EducationDto>> updateEducation(
            @PathVariable UUID id, @Valid @RequestBody EducationRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Education updated",
                studentProfileService.updateEducation(SecurityUtils.getCurrentUserId(), id, req)));
    }

    @DeleteMapping("/me/educations/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> deleteEducation(@PathVariable UUID id) {
        studentProfileService.deleteEducation(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.message("Education removed"));
    }

    // Experiences
    @PostMapping("/me/experiences")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ExperienceDto>> addExperience(@Valid @RequestBody ExperienceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Experience added", studentProfileService.addExperience(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/me/experiences/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ExperienceDto>> updateExperience(
            @PathVariable UUID id, @Valid @RequestBody ExperienceRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Experience updated",
                studentProfileService.updateExperience(SecurityUtils.getCurrentUserId(), id, req)));
    }

    @DeleteMapping("/me/experiences/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> deleteExperience(@PathVariable UUID id) {
        studentProfileService.deleteExperience(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.message("Experience removed"));
    }

    // Projects
    @PostMapping("/me/projects")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ProjectDto>> addProject(@Valid @RequestBody ProjectRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project added", studentProfileService.addProject(SecurityUtils.getCurrentUserId(), req)));
    }

    @PutMapping("/me/projects/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ProjectDto>> updateProject(
            @PathVariable UUID id, @Valid @RequestBody ProjectRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Project updated",
                studentProfileService.updateProject(SecurityUtils.getCurrentUserId(), id, req)));
    }

    @DeleteMapping("/me/projects/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> deleteProject(@PathVariable UUID id) {
        studentProfileService.deleteProject(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.message("Project removed"));
    }

    // Skills
    @PostMapping("/me/skills")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentSkillDto>> upsertSkill(@Valid @RequestBody StudentSkillRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill saved",
                studentProfileService.upsertSkill(SecurityUtils.getCurrentUserId(), req)));
    }

    @DeleteMapping("/me/skills/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Void>> removeSkill(@PathVariable UUID id) {
        studentProfileService.removeSkill(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok(ApiResponse.message("Skill removed"));
    }

    // Bookmarks
    @GetMapping("/me/bookmarks")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<JobSummaryDto>>> getBookmarks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                jobService.getMyBookmarks(SecurityUtils.getCurrentUserId(), PageRequest.of(page, Math.min(size, 50)))));
    }
}
