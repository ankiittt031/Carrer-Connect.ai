package com.careerconnect.service;

import com.careerconnect.entity.Application;
import com.careerconnect.entity.Company;
import com.careerconnect.entity.Interview;
import com.careerconnect.entity.Job;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.User;
import com.careerconnect.enums.InterviewStatus;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.Role;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.ApplicationStatusHistoryRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterviewReminderTest {

    @Test
    void dispatchesReminderNotificationAndStampsReminderSentAt() {
        InterviewRepository interviewRepo = mock(InterviewRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        EmailService emailService = mock(EmailService.class);

        InterviewService service = new InterviewService(
                interviewRepo,
                mock(ApplicationRepository.class),
                mock(ApplicationStatusHistoryRepository.class),
                mock(RecruiterProfileRepository.class),
                mock(StudentProfileRepository.class),
                new ApplicationStateMachine(),
                notificationService,
                emailService
        );

        User studentUser = new User("stu@uni.edu", "h", "Student", Role.STUDENT);
        StudentProfile sp = new StudentProfile(studentUser);
        Company company = new Company("Acme", "acme");
        Job job = new Job();
        job.setTitle("Backend Engineer");
        job.setCompany(company);
        Application app = new Application();
        app.setJob(job);
        app.setStudent(sp);

        Interview interview = new Interview();
        interview.setApplication(app);
        interview.setRecruiter(new RecruiterProfile());
        interview.setRoundName("System Design");
        interview.setScheduledAt(Instant.now().plus(Duration.ofHours(6)));
        interview.setStatus(InterviewStatus.SCHEDULED);

        when(interviewRepo.findDueForReminder(eq(InterviewStatus.SCHEDULED), any(), any()))
                .thenReturn(List.of(interview));

        service.sendUpcomingReminders();

        assertThat(interview.getReminderSentAt()).isNotNull();
        verify(notificationService, times(1)).notify(
                eq(studentUser), eq(NotificationType.INTERVIEW_REMINDER),
                contains("System Design"), any(), eq("/student/interviews"));
        verify(emailService, times(1)).sendEmail(eq("stu@uni.edu"), contains("System Design"), any());
        verify(interviewRepo, times(1)).save(interview);
    }
}
