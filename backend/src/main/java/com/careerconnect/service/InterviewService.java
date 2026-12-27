package com.careerconnect.service;

import com.careerconnect.entity.Application;
import com.careerconnect.entity.ApplicationStatusHistory;
import com.careerconnect.entity.Interview;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.InterviewStatus;
import com.careerconnect.enums.InterviewType;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.Role;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.ApplicationStatusHistoryRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.util.StringUtil;
import com.careerconnect.validation.SafeHttpUrl;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewService.class);

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ApplicationStateMachine stateMachine;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public InterviewService(
            InterviewRepository interviewRepository,
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            StudentProfileRepository studentProfileRepository,
            ApplicationStateMachine stateMachine,
            NotificationService notificationService,
            EmailService emailService
    ) {
        this.interviewRepository = interviewRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.stateMachine = stateMachine;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional
    public InterviewDto schedule(UUID applicationId, ScheduleInterviewRequest req, UserPrincipal actor) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (actor.getRole() != Role.ADMIN && !app.getJob().getRecruiter().getUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only schedule interviews for your own job postings");
        }
        if (app.getStatus().isTerminal()) {
            throw new BadRequestException("Cannot schedule an interview for a closed application (" + app.getStatus() + ")");
        }

        RecruiterProfile recruiter = app.getJob().getRecruiter();
        Interview interview = new Interview();
        interview.setApplication(app);
        interview.setRecruiter(recruiter);
        interview.setRoundName(req.roundName().trim());
        interview.setRoundNumber(req.roundNumber() != null ? req.roundNumber() : 1);
        interview.setInterviewType(req.interviewType());
        interview.setScheduledAt(req.scheduledAt());
        interview.setDurationMinutes(req.durationMinutes() != null ? req.durationMinutes() : 45);
        interview.setMeetingLink(StringUtil.blankToNull(req.meetingLink()));
        interview.setLocation(StringUtil.blankToNull(req.location()));
        interview.setStatus(InterviewStatus.SCHEDULED);
        interview = interviewRepository.save(interview);

        // Transition application into INTERVIEW_SCHEDULED if allowed
        ApplicationStatus previous = app.getStatus();
        if (previous != ApplicationStatus.INTERVIEW_SCHEDULED
                && stateMachine.canTransition(previous, ApplicationStatus.INTERVIEW_SCHEDULED)) {
            app.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
            applicationRepository.save(app);
            historyRepository.save(new ApplicationStatusHistory(
                    app, previous, ApplicationStatus.INTERVIEW_SCHEDULED,
                    recruiter.getUser(), "Scheduled " + interview.getRoundName()
            ));
        }

        notificationService.notify(
                app.getStudent().getUser(), NotificationType.INTERVIEW_SCHEDULED,
                "Interview scheduled: " + interview.getRoundName(),
                app.getJob().getCompany().getName() + " scheduled an interview for " + app.getJob().getTitle() + ".",
                "/student/interviews"
        );
        emailService.sendEmail(
                app.getStudent().getUser().getEmail(),
                "Interview Scheduled — " + app.getJob().getTitle(),
                "Hi " + app.getStudent().getUser().getFullName() + ",\n\n"
                        + app.getJob().getCompany().getName() + " has scheduled '" + interview.getRoundName()
                        + "' at " + interview.getScheduledAt() + " (" + interview.getDurationMinutes() + " min)."
                        + (interview.getMeetingLink() != null ? "\nMeeting Link: " + interview.getMeetingLink() : "")
                        + "\n\n— CareerConnect Team"
        );

        return InterviewDto.from(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewDto> getMyInterviews(UserPrincipal principal) {
        if (principal.getRole() == Role.STUDENT) {
            StudentProfile student = studentProfileRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
            return interviewRepository.findByStudentId(student.getId()).stream().map(InterviewDto::from).toList();
        }
        if (principal.getRole() == Role.RECRUITER) {
            RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
            return interviewRepository.findByRecruiterIdOrderByScheduledAtAsc(recruiter.getId())
                    .stream().map(InterviewDto::from).toList();
        }
        return interviewRepository.findAllByOrderByScheduledAtDesc(PageRequest.of(0, 100))
                .getContent().stream().map(InterviewDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewDto> getForApplication(UUID applicationId, UserPrincipal viewer) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        boolean allowed = viewer.getRole() == Role.ADMIN
                || app.getStudent().getUser().getId().equals(viewer.getId())
                || app.getJob().getRecruiter().getUser().getId().equals(viewer.getId());
        if (!allowed) {
            throw new ForbiddenException("You do not have permission to view these interviews");
        }
        return interviewRepository.findByApplicationIdOrderByRoundNumberAscScheduledAtAsc(applicationId)
                .stream().map(InterviewDto::from).toList();
    }

    @Transactional
    public InterviewDto update(UUID interviewId, UpdateInterviewRequest req, UserPrincipal actor) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
        assertCanManage(interview, actor);

        if (req.scheduledAt() != null) interview.setScheduledAt(req.scheduledAt());
        if (req.durationMinutes() != null) interview.setDurationMinutes(req.durationMinutes());
        if (req.meetingLink() != null) interview.setMeetingLink(StringUtil.blankToNull(req.meetingLink()));
        if (req.location() != null) interview.setLocation(StringUtil.blankToNull(req.location()));
        if (req.status() != null) interview.setStatus(req.status());
        if (req.feedback() != null) interview.setFeedback(StringUtil.blankToNull(req.feedback()));
        if (req.rating() != null) interview.setRating(req.rating());

        interview = interviewRepository.save(interview);

        notificationService.notify(
                interview.getApplication().getStudent().getUser(), NotificationType.INTERVIEW_UPDATED,
                "Interview updated: " + interview.getRoundName(),
                "Your interview status/details for " + interview.getApplication().getJob().getTitle()
                        + " were updated (" + interview.getStatus() + ").",
                "/student/interviews"
        );
        return InterviewDto.from(interview);
    }

    /** Idempotently dispatches reminders for scheduled interviews starting within the next 24 hours. */
    @Scheduled(fixedRate = 3_600_000L, initialDelay = 120_000L)
    @Transactional
    public void sendUpcomingReminders() {
        Instant now = Instant.now();
        Instant windowEnd = now.plus(Duration.ofHours(24));
        List<Interview> due = interviewRepository.findDueForReminder(InterviewStatus.SCHEDULED, now, windowEnd);
        for (Interview i : due) {
            Application app = i.getApplication();
            notificationService.notify(
                    app.getStudent().getUser(),
                    NotificationType.INTERVIEW_REMINDER,
                    "Upcoming interview reminder: " + i.getRoundName(),
                    "Your interview with " + app.getJob().getCompany().getName() + " for "
                            + app.getJob().getTitle() + " is scheduled at " + i.getScheduledAt() + ".",
                    "/student/interviews"
            );
            emailService.sendEmail(
                    app.getStudent().getUser().getEmail(),
                    "Reminder: Upcoming Interview — " + i.getRoundName(),
                    "Hi " + app.getStudent().getUser().getFullName() + ",\n\n"
                            + "This is a reminder that '" + i.getRoundName() + "' with "
                            + app.getJob().getCompany().getName() + " is scheduled for " + i.getScheduledAt() + "."
                            + (i.getMeetingLink() != null ? "\nMeeting Link: " + i.getMeetingLink() : "")
                            + "\n\n— CareerConnect Team"
            );
            i.setReminderSentAt(now);
            interviewRepository.save(i);
            log.info("Sent interview reminder for interview {}", i.getId());
        }
    }

    private void assertCanManage(Interview interview, UserPrincipal actor) {
        if (actor.getRole() == Role.ADMIN) return;
        if (!interview.getRecruiter().getUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only modify interviews you scheduled");
        }
    }

    public record ScheduleInterviewRequest(
            @NotBlank @Size(max = 120) String roundName,
            @Min(1) @Max(10) Integer roundNumber,
            @NotNull InterviewType interviewType,
            @NotNull Instant scheduledAt,
            @Min(10) @Max(480) Integer durationMinutes,
            @SafeHttpUrl @Size(max = 500) String meetingLink,
            @Size(max = 255) String location
    ) {}

    public record UpdateInterviewRequest(
            Instant scheduledAt,
            @Min(10) @Max(480) Integer durationMinutes,
            @SafeHttpUrl @Size(max = 500) String meetingLink,
            @Size(max = 255) String location,
            InterviewStatus status,
            @Size(max = 3000) String feedback,
            @Min(1) @Max(5) Integer rating
    ) {}

    public record InterviewDto(
            UUID id, UUID applicationId, UUID jobId, String jobTitle, String companyName,
            UUID studentId, String studentName, String studentEmail,
            String recruiterName, String roundName, int roundNumber, InterviewType interviewType,
            Instant scheduledAt, int durationMinutes, String meetingLink, String location,
            InterviewStatus status, String feedback, Integer rating, Instant createdAt
    ) {
        public static InterviewDto from(Interview i) {
            Application a = i.getApplication();
            return new InterviewDto(
                    i.getId(), a.getId(), a.getJob().getId(), a.getJob().getTitle(),
                    a.getJob().getCompany().getName(), a.getStudent().getId(),
                    a.getStudent().getUser().getFullName(), a.getStudent().getUser().getEmail(),
                    i.getRecruiter().getUser().getFullName(), i.getRoundName(), i.getRoundNumber(),
                    i.getInterviewType(), i.getScheduledAt(), i.getDurationMinutes(),
                    i.getMeetingLink(), i.getLocation(), i.getStatus(), i.getFeedback(),
                    i.getRating(), i.getCreatedAt()
            );
        }
    }
}
