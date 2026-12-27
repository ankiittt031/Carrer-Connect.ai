package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.Application;
import com.careerconnect.entity.ApplicationStatusHistory;
import com.careerconnect.entity.Job;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.Resume;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.entity.User;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.enums.Role;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ConflictException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.ApplicationStatusHistoryRepository;
import com.careerconnect.repository.JobRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.ResumeRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.StudentSkillRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.service.eligibility.EligibilityEngine;
import com.careerconnect.service.eligibility.EligibilityEvaluation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final JobRepository jobRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final EligibilityEngine eligibilityEngine;
    private final ApplicationStateMachine stateMachine;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final EmailService emailService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            JobRepository jobRepository,
            StudentProfileRepository studentProfileRepository,
            StudentSkillRepository studentSkillRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            ResumeRepository resumeRepository,
            UserRepository userRepository,
            EligibilityEngine eligibilityEngine,
            ApplicationStateMachine stateMachine,
            NotificationService notificationService,
            AuditService auditService,
            EmailService emailService
    ) {
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.jobRepository = jobRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.eligibilityEngine = eligibilityEngine;
        this.stateMachine = stateMachine;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.emailService = emailService;
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public ApplicationDto apply(UUID jobId, UUID studentUserId, ApplyRequest req) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        if (job.getStatus() != JobStatus.ACTIVE) {
            throw new BadRequestException("This job is no longer accepting applications");
        }
        if (job.getApplicationDeadline() != null && Instant.now().isAfter(job.getApplicationDeadline())) {
            throw new BadRequestException("The application deadline for this job has passed");
        }
        if (applicationRepository.existsByJobIdAndStudentId(jobId, student.getId())) {
            throw new ConflictException("You have already applied to this job");
        }

        Resume resume = null;
        if (req != null && req.resumeId() != null) {
            resume = resumeRepository.findByIdAndStudentId(req.resumeId(), student.getId())
                    .orElseThrow(() -> new BadRequestException("Selected resume does not belong to you"));
        } else {
            resume = resumeRepository.findByStudentIdAndPrimaryTrue(student.getId()).orElse(null);
        }

        List<StudentSkill> studentSkills = studentSkillRepository.findByStudentId(student.getId());
        EligibilityEvaluation eval = eligibilityEngine.evaluate(student, studentSkills, job);

        if (!eval.eligible() && (req == null || !Boolean.TRUE.equals(req.acknowledgeIneligible()))) {
            throw new BadRequestException(eval.summary());
        }

        Application app = new Application();
        app.setJob(job);
        app.setStudent(student);
        app.setResume(resume);
        app.setCoverLetter(req != null && req.coverLetter() != null && !req.coverLetter().isBlank()
                ? req.coverLetter().trim() : null);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setEligibilityPassed(eval.eligible());
        app.setEligibilityScore(eval.score());
        app.setEligibilitySummary(eval.summary());
        app = applicationRepository.save(app);

        historyRepository.save(new ApplicationStatusHistory(
                app, null, ApplicationStatus.APPLIED, student.getUser(), "Application submitted"
        ));

        notificationService.notify(
                student.getUser(), NotificationType.APPLICATION_SUBMITTED,
                "Application submitted",
                "Your application for " + job.getTitle() + " at " + job.getCompany().getName() + " was submitted.",
                "/student/applications"
        );
        notificationService.notify(
                job.getRecruiter().getUser(), NotificationType.NEW_APPLICANT,
                "New applicant for " + job.getTitle(),
                student.getUser().getFullName() + " applied (Eligibility score: " + eval.score() + "%).",
                "/recruiter/jobs/" + job.getId() + "/applicants"
        );
        emailService.sendEmail(
                student.getUser().getEmail(),
                "Application Received — " + job.getTitle() + " at " + job.getCompany().getName(),
                "Hi " + student.getUser().getFullName() + ",\n\n"
                        + "Your application for " + job.getTitle() + " at " + job.getCompany().getName()
                        + " has been submitted successfully.\n"
                        + "Eligibility Score: " + eval.score() + "%\n"
                        + "Summary: " + eval.summary() + "\n\n"
                        + "Track your status anytime at CareerConnect.\n\n— CareerConnect Team"
        );
        emailService.sendEmail(
                job.getRecruiter().getUser().getEmail(),
                "New Application — " + student.getUser().getFullName() + " applied for " + job.getTitle(),
                "Hi " + job.getRecruiter().getUser().getFullName() + ",\n\n"
                        + student.getUser().getFullName() + " (" + student.getUser().getEmail() + ") "
                        + "applied to " + job.getTitle() + ".\n"
                        + "Eligibility Score: " + eval.score() + "% (" + (eval.eligible() ? "Eligible" : "Needs Review") + ")\n\n"
                        + "Review the applicant in your CareerConnect recruiter dashboard.\n\n— CareerConnect Team"
        );
        auditService.record(student.getUser(), "APPLICATION_SUBMITTED", "APPLICATION", app.getId().toString(),
                Map.of("jobId", jobId.toString(), "eligible", eval.eligible()), null);

        return toDto(app);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> getMyApplications(UUID studentUserId, Pageable pageable) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return mapPageBatch(applicationRepository.findByStudentIdOrderByAppliedAtDesc(student.getId(), pageable));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> getApplicantsForJob(
            UUID jobId, ApplicationStatus status, UserPrincipal viewer, Pageable pageable
    ) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        assertCanManageJobApplications(job, viewer);

        Page<Application> page = (status != null)
                ? applicationRepository.findByJobIdAndStatusOrderByAppliedAtDesc(jobId, status, pageable)
                : applicationRepository.findByJobIdOrderByAppliedAtDesc(jobId, pageable);
        return mapPageBatch(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> getAllRecruiterApplications(UUID recruiterUserId, Pageable pageable) {
        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        return mapPageBatch(applicationRepository.findByRecruiterId(rp.getId(), pageable));
    }

    @Transactional(readOnly = true)
    public ApplicationDto getById(UUID applicationId, UserPrincipal viewer) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        assertCanViewApplication(app, viewer);
        return toDto(app);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryDto> getHistory(UUID applicationId, UserPrincipal viewer) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        assertCanViewApplication(app, viewer);
        return historyRepository.findByApplicationIdOrderByChangedAtDesc(applicationId)
                .stream().map(StatusHistoryDto::from).toList();
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public ApplicationDto updateStatus(UUID applicationId, UpdateStatusRequest req, UserPrincipal actor) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        assertCanManageJobApplications(app.getJob(), actor);

        ApplicationStatus from = app.getStatus();
        ApplicationStatus to = req.status();
        stateMachine.validateTransition(from, to);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));

        app.setStatus(to);
        app = applicationRepository.save(app);

        historyRepository.save(new ApplicationStatusHistory(app, from, to, actorUser, req.note()));

        // Keep student placement status aligned when selected or interviewing
        StudentProfile student = app.getStudent();
        if (to == ApplicationStatus.SELECTED) {
            student.setPlacementStatus(PlacementStatus.PLACED);
            studentProfileRepository.save(student);
        } else if (to == ApplicationStatus.INTERVIEW_SCHEDULED && student.getPlacementStatus() == PlacementStatus.SEEKING) {
            student.setPlacementStatus(PlacementStatus.INTERVIEWING);
            studentProfileRepository.save(student);
        }

        notificationService.notify(
                student.getUser(), NotificationType.APPLICATION_STATUS_CHANGED,
                "Application update: " + formatStatus(to),
                "Your application for " + app.getJob().getTitle() + " at " + app.getJob().getCompany().getName()
                        + " moved to " + formatStatus(to) + ".",
                "/student/applications"
        );
        emailService.sendEmail(
                student.getUser().getEmail(),
                "Application Status Updated — " + app.getJob().getTitle(),
                "Hi " + student.getUser().getFullName() + ",\n\nYour application status for "
                        + app.getJob().getTitle() + " at " + app.getJob().getCompany().getName()
                        + " has been updated to: " + formatStatus(to) + "."
                        + (req.note() != null && !req.note().isBlank() ? "\n\nNote: " + req.note() : "")
                        + "\n\n— CareerConnect Team"
        );
        auditService.record(actorUser, "APPLICATION_STATUS_UPDATED", "APPLICATION", app.getId().toString(),
                Map.of("from", from.name(), "to", to.name()), null);

        return toDto(app);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public ApplicationDto withdraw(UUID applicationId, UUID studentUserId, String reason) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!app.getStudent().getUser().getId().equals(studentUserId)) {
            throw new ForbiddenException("You can only withdraw your own applications");
        }
        ApplicationStatus from = app.getStatus();
        stateMachine.validateTransition(from, ApplicationStatus.WITHDRAWN);

        app.setStatus(ApplicationStatus.WITHDRAWN);
        app = applicationRepository.save(app);

        historyRepository.save(new ApplicationStatusHistory(
                app, from, ApplicationStatus.WITHDRAWN, app.getStudent().getUser(),
                reason != null && !reason.isBlank() ? reason.trim() : "Withdrawn by candidate"
        ));
        return toDto(app);
    }

    @Transactional
    public ApplicationDto updateNotes(UUID applicationId, String notes, UserPrincipal actor) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        assertCanManageJobApplications(app.getJob(), actor);
        app.setRecruiterNotes(notes != null ? notes.trim() : null);
        return toDto(applicationRepository.save(app));
    }

    private void assertCanViewApplication(Application app, UserPrincipal viewer) {
        if (viewer.getRole() == Role.ADMIN) return;
        if (app.getStudent().getUser().getId().equals(viewer.getId())) return;
        if (app.getJob().getRecruiter().getUser().getId().equals(viewer.getId())) return;
        throw new ForbiddenException("You do not have permission to view this application");
    }

    private void assertCanManageJobApplications(Job job, UserPrincipal actor) {
        if (actor.getRole() == Role.ADMIN) return;
        if (!job.getRecruiter().getUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only manage applications for your own job postings");
        }
    }

    private PagedResponse<ApplicationDto> mapPageBatch(Page<Application> page) {
        List<UUID> studentIds = page.getContent().stream()
                .map(a -> a.getStudent().getId())
                .distinct()
                .toList();
        Map<UUID, List<String>> skillsByStudent = new HashMap<>();
        if (!studentIds.isEmpty()) {
            studentSkillRepository.findByStudentIdIn(studentIds).forEach(ss ->
                    skillsByStudent.computeIfAbsent(ss.getStudent().getId(), k -> new ArrayList<>())
                            .add(ss.getSkill().getName()));
        }
        return PagedResponse.from(page.map(a -> toDto(
                a, skillsByStudent.getOrDefault(a.getStudent().getId(), Collections.emptyList()))));
    }

    private ApplicationDto toDto(Application a) {
        List<String> studentSkills = studentSkillRepository.findByStudentId(a.getStudent().getId()).stream()
                .map(ss -> ss.getSkill().getName()).toList();
        return toDto(a, studentSkills);
    }

    private ApplicationDto toDto(Application a, List<String> studentSkills) {
        return new ApplicationDto(
                a.getId(), a.getJob().getId(), a.getJob().getTitle(),
                a.getJob().getCompany().getId(), a.getJob().getCompany().getName(),
                a.getJob().getLocation(), a.getJob().getWorkMode().name(),
                a.getStudent().getId(), a.getStudent().getUser().getFullName(),
                a.getStudent().getUser().getEmail(), a.getStudent().getDegree(),
                a.getStudent().getBranch(), a.getStudent().getGraduationYear(),
                a.getStudent().getCgpa(), studentSkills,
                a.getResume() != null ? a.getResume().getId() : null,
                a.getResume() != null ? a.getResume().getOriginalFilename() : null,
                a.getCoverLetter(), a.getStatus(), stateMachine.allowedNext(a.getStatus()),
                a.isEligibilityPassed(), a.getEligibilityScore(), a.getEligibilitySummary(),
                a.getRecruiterNotes(), a.getAppliedAt(), a.getUpdatedAt()
        );
    }

    private String formatStatus(ApplicationStatus s) {
        return s.name().replace('_', ' ');
    }

    public record ApplyRequest(
            UUID resumeId,
            @Size(max = 3000) String coverLetter,
            Boolean acknowledgeIneligible
    ) {}

    public record UpdateStatusRequest(
            @NotNull ApplicationStatus status,
            @Size(max = 600) String note
    ) {}

    public record UpdateNotesRequest(@Size(max = 3000) String notes) {}

    public record StatusHistoryDto(
            UUID id, ApplicationStatus fromStatus, ApplicationStatus toStatus,
            String changedByName, String note, Instant changedAt
    ) {
        public static StatusHistoryDto from(ApplicationStatusHistory h) {
            return new StatusHistoryDto(
                    h.getId(), h.getFromStatus(), h.getToStatus(),
                    h.getChangedBy() != null ? h.getChangedBy().getFullName() : "System",
                    h.getNote(), h.getChangedAt()
            );
        }
    }

    public record ApplicationDto(
            UUID id, UUID jobId, String jobTitle, UUID companyId, String companyName,
            String jobLocation, String workMode,
            UUID studentId, String studentName, String studentEmail, String studentDegree,
            String studentBranch, Integer graduationYear, java.math.BigDecimal studentCgpa,
            List<String> studentSkills,
            UUID resumeId, String resumeFilename, String coverLetter,
            ApplicationStatus status, Set<ApplicationStatus> allowedNextStatuses,
            boolean eligibilityPassed, java.math.BigDecimal eligibilityScore,
            String eligibilitySummary, String recruiterNotes,
            Instant appliedAt, Instant updatedAt
    ) {}
}
