package com.careerconnect.service;

import com.careerconnect.entity.Application;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.InterviewStatus;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.enums.ReportStatus;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.CompanyRepository;
import com.careerconnect.repository.ContentReportRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.repository.JobBookmarkRepository;
import com.careerconnect.repository.JobRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.UserRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalyticsService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final InterviewRepository interviewRepository;
    private final JobBookmarkRepository bookmarkRepository;
    private final ContentReportRepository reportRepository;

    public AnalyticsService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            InterviewRepository interviewRepository,
            JobBookmarkRepository bookmarkRepository,
            ContentReportRepository reportRepository
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.interviewRepository = interviewRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "analytics", key = "'public'")
    public PublicStatsDto getPublicStats() {
        return new PublicStatsDto(
                userRepository.countByRole(Role.STUDENT),
                companyRepository.countByVerifiedTrue(),
                jobRepository.countByStatus(JobStatus.ACTIVE),
                applicationRepository.countByStatus(ApplicationStatus.SELECTED)
        );
    }

    @Transactional(readOnly = true)
    public StudentAnalyticsDto getStudentAnalytics(UUID studentUserId) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        UUID sid = student.getId();
        List<Application> myApps = applicationRepository.findByStudentId(sid);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        myApps.forEach(a -> byStatus.merge(a.getStatus().name(), 1L, Long::sum));

        long upcomingInterviews = interviewRepository.findByStudentId(sid).stream()
                .filter(i -> i.getStatus() == InterviewStatus.SCHEDULED && i.getScheduledAt().isAfter(Instant.now()))
                .count();

        return new StudentAnalyticsDto(
                myApps.size(),
                byStatus.getOrDefault(ApplicationStatus.SHORTLISTED.name(), 0L),
                upcomingInterviews,
                byStatus.getOrDefault(ApplicationStatus.SELECTED.name(), 0L),
                bookmarkRepository.findByStudentId(sid).size(),
                jobRepository.countByStatus(JobStatus.ACTIVE),
                student.getPlacementStatus(),
                byStatus
        );
    }

    @Transactional(readOnly = true)
    public RecruiterAnalyticsDto getRecruiterAnalytics(UUID recruiterUserId) {
        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        UUID rid = rp.getId();

        Map<String, Long> funnel = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            funnel.put(s.name(), 0L);
        }
        for (Object[] row : applicationRepository.countByRecruiterGroupedByStatus(rid)) {
            funnel.put(((ApplicationStatus) row[0]).name(), (Long) row[1]);
        }

        long totalJobs = jobRepository.countByRecruiterId(rid);
        long activeJobs = jobRepository.countByRecruiterIdAndStatus(rid, JobStatus.ACTIVE);
        long totalApplicants = applicationRepository.countByJobRecruiterId(rid);
        long shortlisted = applicationRepository.countByJobRecruiterIdAndStatus(rid, ApplicationStatus.SHORTLISTED);
        long selected = applicationRepository.countByJobRecruiterIdAndStatus(rid, ApplicationStatus.SELECTED);
        long upcomingInterviews = interviewRepository
                .countByRecruiterIdAndStatusAndScheduledAtAfter(rid, InterviewStatus.SCHEDULED, Instant.now());

        return new RecruiterAnalyticsDto(
                rp.getVerificationStatus(), totalJobs, activeJobs, totalApplicants,
                shortlisted, selected, upcomingInterviews, funnel
        );
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "analytics", key = "'admin'")
    public AdminAnalyticsDto getAdminAnalytics() {
        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long placedStudents = studentProfileRepository.countByPlacementStatus(PlacementStatus.PLACED);
        long activeRecruiters = recruiterProfileRepository.countByVerificationStatus(VerificationStatus.VERIFIED);
        long pendingRecruiters = recruiterProfileRepository.countByVerificationStatus(VerificationStatus.PENDING);
        long totalCompanies = companyRepository.count();
        long verifiedCompanies = companyRepository.countByVerifiedTrue();
        long totalJobs = jobRepository.count();
        long activeJobs = jobRepository.countByStatus(JobStatus.ACTIVE);
        long totalApplications = applicationRepository.count();
        long shortlisted = applicationRepository.countByStatus(ApplicationStatus.SHORTLISTED);
        long selected = applicationRepository.countByStatus(ApplicationStatus.SELECTED);
        long openReports = reportRepository.countByStatus(ReportStatus.OPEN);

        double placementRate = totalStudents > 0
                ? Math.round((placedStudents * 1000.0) / totalStudents) / 10.0
                : 0.0;

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            statusBreakdown.put(s.name(), 0L);
        }
        for (Object[] row : applicationRepository.countGroupedByStatus()) {
            statusBreakdown.put(((ApplicationStatus) row[0]).name(), (Long) row[1]);
        }

        // Compute real 6-month trend using lightweight projection query (avoids loading full entities)
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        Instant sixMonthsAgo = currentMonth.minusMonths(5).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Map<YearMonth, long[]> buckets = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            buckets.put(currentMonth.minusMonths(i), new long[]{0L, 0L, 0L});
        }
        for (Object[] row : applicationRepository.findTrendRowsSince(sixMonthsAgo)) {
            Instant appliedAt = (Instant) row[0];
            ApplicationStatus appStatus = (ApplicationStatus) row[1];
            YearMonth ym = YearMonth.from(appliedAt.atZone(ZoneOffset.UTC));
            long[] counts = buckets.get(ym);
            if (counts != null) {
                counts[0]++;
                if (appStatus == ApplicationStatus.SHORTLISTED
                        || appStatus == ApplicationStatus.INTERVIEW_SCHEDULED
                        || appStatus == ApplicationStatus.SELECTED) {
                    counts[1]++;
                }
                if (appStatus == ApplicationStatus.SELECTED) {
                    counts[2]++;
                }
            }
        }
        List<MonthlyTrendPoint> trends = new ArrayList<>();
        buckets.forEach((ym, c) -> trends.add(new MonthlyTrendPoint(ym.format(MONTH_FMT), c[0], c[1], c[2])));

        return new AdminAnalyticsDto(
                totalStudents, placedStudents, placementRate,
                activeRecruiters, pendingRecruiters,
                totalCompanies, verifiedCompanies,
                totalJobs, activeJobs,
                totalApplications, shortlisted, selected, openReports,
                statusBreakdown, trends
        );
    }

    public record PublicStatsDto(long totalStudents, long verifiedCompanies, long activeJobs, long totalSelections) {}

    public record StudentAnalyticsDto(
            long totalApplications, long shortlisted, long upcomingInterviews,
            long selected, long savedJobs, long activeOpenJobs,
            PlacementStatus placementStatus, Map<String, Long> applicationsByStatus
    ) {}

    public record RecruiterAnalyticsDto(
            VerificationStatus verificationStatus, long totalJobs, long activeJobs,
            long totalApplicants, long shortlisted, long selected,
            long upcomingInterviews, Map<String, Long> pipelineFunnel
    ) {}

    public record MonthlyTrendPoint(String month, long applications, long shortlisted, long selected) {}

    public record AdminAnalyticsDto(
            long totalStudents, long placedStudents, double placementRatePercent,
            long activeRecruiters, long pendingRecruiters,
            long totalCompanies, long verifiedCompanies,
            long totalJobs, long activeJobs,
            long totalApplications, long shortlistedApplications, long selectedApplications,
            long openReports,
            Map<String, Long> applicationsByStatus,
            List<MonthlyTrendPoint> monthlyTrends
    ) {}
}
