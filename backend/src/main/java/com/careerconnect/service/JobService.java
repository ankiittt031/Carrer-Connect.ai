package com.careerconnect.service;

import com.careerconnect.dto.response.PagedResponse;
import com.careerconnect.entity.Job;
import com.careerconnect.entity.JobBookmark;
import com.careerconnect.entity.JobRequiredSkill;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.Skill;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.Proficiency;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.enums.WorkMode;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.JobBookmarkRepository;
import com.careerconnect.repository.JobRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.SkillRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.StudentSkillRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.service.CompanyService.CompanyDto;
import com.careerconnect.service.eligibility.EligibilityEngine;
import com.careerconnect.service.eligibility.EligibilityEvaluation;
import com.careerconnect.util.SlugUtil;
import com.careerconnect.util.StringUtil;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final JobRepository jobRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final JobBookmarkRepository bookmarkRepository;
    private final ApplicationRepository applicationRepository;
    private final EligibilityEngine eligibilityEngine;
    private final AuditService auditService;

    public JobService(
            JobRepository jobRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            StudentProfileRepository studentProfileRepository,
            StudentSkillRepository studentSkillRepository,
            SkillRepository skillRepository,
            JobBookmarkRepository bookmarkRepository,
            ApplicationRepository applicationRepository,
            EligibilityEngine eligibilityEngine,
            AuditService auditService
    ) {
        this.jobRepository = jobRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.applicationRepository = applicationRepository;
        this.eligibilityEngine = eligibilityEngine;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobSummaryDto> searchJobs(
            String query,
            String location,
            WorkMode workMode,
            JobType jobType,
            BigDecimal salaryMin,
            BigDecimal experienceMax,
            List<Long> skillIds,
            JobStatus statusFilter,
            Pageable pageable,
            UserPrincipal viewer
    ) {
        JobStatus effectiveStatus = (viewer != null && viewer.getRole() == Role.ADMIN && statusFilter != null)
                ? statusFilter
                : JobStatus.ACTIVE;

        Specification<Job> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), effectiveStatus));
            if (effectiveStatus == JobStatus.ACTIVE) {
                predicates.add(cb.or(
                        cb.isNull(root.get("applicationDeadline")),
                        cb.greaterThan(root.get("applicationDeadline"), Instant.now())
                ));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("company").get("name")), pattern)
                ));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase() + "%"));
            }
            if (workMode != null) {
                predicates.add(cb.equal(root.get("workMode"), workMode));
            }
            if (jobType != null) {
                predicates.add(cb.equal(root.get("jobType"), jobType));
            }
            if (salaryMin != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("salaryMax"), salaryMin));
            }
            if (experienceMax != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("minExperienceYears"), experienceMax));
            }
            if (skillIds != null && !skillIds.isEmpty()) {
                Subquery<UUID> sq = cq.subquery(UUID.class);
                Root<JobRequiredSkill> jrs = sq.from(JobRequiredSkill.class);
                sq.select(jrs.get("job").get("id")).where(jrs.get("skill").get("id").in(skillIds));
                predicates.add(root.get("id").in(sq));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Set<UUID> bookmarkedJobIds = new HashSet<>();
        Set<UUID> appliedJobIds = new HashSet<>();
        if (viewer != null && viewer.getRole() == Role.STUDENT) {
            studentProfileRepository.findByUserId(viewer.getId()).ifPresent(student -> {
                bookmarkRepository.findByStudentId(student.getId())
                        .forEach(b -> bookmarkedJobIds.add(b.getJob().getId()));
                applicationRepository.findByStudentId(student.getId())
                        .forEach(a -> appliedJobIds.add(a.getJob().getId()));
            });
        }

        Page<Job> jobPage = jobRepository.findAll(spec, pageable);
        Map<UUID, Long> applicantCounts = loadApplicantCounts(jobPage.getContent());

        Page<JobSummaryDto> page = jobPage.map(job -> toSummary(
                job,
                bookmarkedJobIds.contains(job.getId()),
                appliedJobIds.contains(job.getId()),
                applicantCounts.getOrDefault(job.getId(), 0L)));
        return PagedResponse.from(page);
    }

    @Transactional
    public JobDetailDto getJobDetail(UUID jobId, UserPrincipal viewer) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        boolean isAdmin = viewer != null && viewer.getRole() == Role.ADMIN;
        boolean isOwner = viewer != null && job.getRecruiter().getUser().getId().equals(viewer.getId());

        // Prevent non-owners/non-admins from accessing DRAFT, PAUSED, CLOSED, or EXPIRED postings
        if (job.getStatus() != JobStatus.ACTIVE && !isAdmin && !isOwner) {
            throw new ResourceNotFoundException("Job not found");
        }

        if (job.getStatus() == JobStatus.ACTIVE && !isOwner && !isAdmin) {
            job.setViewsCount(job.getViewsCount() + 1);
            jobRepository.save(job);
        }

        boolean bookmarked = false;
        boolean applied = false;
        EligibilityEvaluation eligibility = null;

        if (viewer != null && viewer.getRole() == Role.STUDENT) {
            StudentProfile student = studentProfileRepository.findByUserId(viewer.getId()).orElse(null);
            if (student != null) {
                bookmarked = bookmarkRepository.existsByStudentIdAndJobId(student.getId(), jobId);
                applied = applicationRepository.existsByJobIdAndStudentId(jobId, student.getId());
                List<StudentSkill> studentSkills = studentSkillRepository.findByStudentId(student.getId());
                eligibility = eligibilityEngine.evaluate(student, studentSkills, job);
            }
        }

        return toDetail(job, bookmarked, applied, eligibility);
    }

    @Transactional(readOnly = true)
    public EligibilityEvaluation checkEligibility(UUID jobId, UUID studentUserId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        List<StudentSkill> skills = studentSkillRepository.findByStudentId(student.getId());
        return eligibilityEngine.evaluate(student, skills, job);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public JobDetailDto createJob(UUID recruiterUserId, JobRequest req) {
        RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(recruiterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));

        if (recruiter.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ForbiddenException("Your recruiter account must be verified by an admin before posting jobs");
        }
        validateSalaryRange(req.salaryMin(), req.salaryMax());

        Job job = new Job();
        job.setCompany(recruiter.getCompany());
        job.setRecruiter(recruiter);
        job.setSlug(SlugUtil.toUniqueSlug(req.title()));
        applyJobFields(job, req);
        job.setStatus(req.status() != null ? req.status() : JobStatus.ACTIVE);

        job = jobRepository.save(job);
        syncRequiredSkills(job, req.requiredSkills());
        job = jobRepository.save(job);

        auditService.record(recruiter.getUser(), "JOB_CREATED", "JOB", job.getId().toString(),
                java.util.Map.of("title", job.getTitle(), "status", job.getStatus().name()), null);
        return toDetail(job, false, false, null);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public JobDetailDto updateJob(UUID jobId, JobRequest req, UserPrincipal actor) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        assertCanManageJob(job, actor);
        validateSalaryRange(req.salaryMin(), req.salaryMax());

        applyJobFields(job, req);
        if (req.status() != null) {
            job.setStatus(req.status());
        }
        syncRequiredSkills(job, req.requiredSkills());
        job = jobRepository.save(job);
        return toDetail(job, false, false, null);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public JobDetailDto updateStatus(UUID jobId, JobStatus status, UserPrincipal actor) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        assertCanManageJob(job, actor);
        job.setStatus(status);
        job = jobRepository.save(job);
        return toDetail(job, false, false, null);
    }

    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public void deleteJob(UUID jobId, UserPrincipal actor) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        assertCanManageJob(job, actor);
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobSummaryDto> getRecruiterJobs(UUID recruiterUserId, Pageable pageable) {
        RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(recruiterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        Page<Job> jobPage = jobRepository.findByRecruiterId(recruiter.getId(), pageable);
        Map<UUID, Long> counts = loadApplicantCounts(jobPage.getContent());
        return PagedResponse.from(jobPage.map(j -> toSummary(j, false, false, counts.getOrDefault(j.getId(), 0L))));
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobSummaryDto> getAllJobsForAdmin(JobStatus status, String query, Pageable pageable) {
        Page<Job> jobPage = jobRepository.searchForAdmin(status, query, pageable);
        Map<UUID, Long> counts = loadApplicantCounts(jobPage.getContent());
        return PagedResponse.from(jobPage.map(j -> toSummary(j, false, false, counts.getOrDefault(j.getId(), 0L))));
    }

    // ---- Bookmarks ----
    @Transactional
    public void bookmarkJob(UUID jobId, UUID studentUserId) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!bookmarkRepository.existsByStudentIdAndJobId(student.getId(), jobId)) {
            bookmarkRepository.save(new JobBookmark(student, job));
        }
    }

    @Transactional
    public void removeBookmark(UUID jobId, UUID studentUserId) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        bookmarkRepository.deleteByStudentIdAndJobId(student.getId(), jobId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobSummaryDto> getMyBookmarks(UUID studentUserId, Pageable pageable) {
        StudentProfile student = studentProfileRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Set<UUID> appliedJobIds = new HashSet<>();
        applicationRepository.findByStudentId(student.getId())
                .forEach(a -> appliedJobIds.add(a.getJob().getId()));
        Page<JobBookmark> bmPage = bookmarkRepository.findByStudentIdOrderByCreatedAtDesc(student.getId(), pageable);
        Map<UUID, Long> counts = loadApplicantCounts(bmPage.getContent().stream().map(JobBookmark::getJob).toList());
        Page<JobSummaryDto> page = bmPage.map(b -> toSummary(
                b.getJob(), true, appliedJobIds.contains(b.getJob().getId()),
                counts.getOrDefault(b.getJob().getId(), 0L)));
        return PagedResponse.from(page);
    }

    /** Scheduled job to expire active postings whose deadline has passed. Runs every 15 minutes. */
    @Scheduled(fixedRate = 900_000L, initialDelay = 60_000L)
    @Transactional
    @CacheEvict(value = "analytics", allEntries = true)
    public void expirePastDeadlineJobs() {
        int expired = jobRepository.expirePastDeadlineJobs(JobStatus.ACTIVE, JobStatus.EXPIRED, Instant.now());
        if (expired > 0) {
            log.info("Expired {} job posting(s) past their application deadline", expired);
        }
    }

    private void assertCanManageJob(Job job, UserPrincipal actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (!job.getRecruiter().getUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only manage jobs that you created");
        }
    }

    private void validateSalaryRange(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && max.compareTo(min) < 0) {
            throw new BadRequestException("Maximum salary must be greater than or equal to minimum salary");
        }
    }

    private void applyJobFields(Job job, JobRequest req) {
        job.setTitle(req.title().trim());
        job.setDescription(req.description().trim());
        job.setResponsibilities(StringUtil.blankToNull(req.responsibilities()));
        job.setLocation(req.location().trim());
        job.setWorkMode(req.workMode());
        job.setJobType(req.jobType());
        job.setSalaryMin(req.salaryMin());
        job.setSalaryMax(req.salaryMax());
        job.setCurrency(req.currency() != null && !req.currency().isBlank() ? req.currency().trim().toUpperCase() : "INR");
        job.setMinCgpa(req.minCgpa() != null ? req.minCgpa() : BigDecimal.ZERO);
        job.setMaxBacklogs(req.maxBacklogs() != null ? req.maxBacklogs() : 0);
        job.setAllowedDegrees(StringUtil.blankToNull(req.allowedDegrees()));
        job.setGraduationYears(StringUtil.blankToNull(req.graduationYears()));
        job.setMinExperienceYears(req.minExperienceYears() != null ? req.minExperienceYears() : BigDecimal.ZERO);
        job.setOpenings(req.openings() != null ? req.openings() : 1);
        job.setApplicationDeadline(req.applicationDeadline());
    }

    private void syncRequiredSkills(Job job, List<RequiredSkillInput> inputs) {
        job.getRequiredSkills().clear();
        if (inputs == null || inputs.isEmpty()) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (RequiredSkillInput input : inputs) {
            if (!seen.add(input.skillId())) continue;
            Skill skill = skillRepository.findById(input.skillId())
                    .orElseThrow(() -> new ResourceNotFoundException("Skill not found: " + input.skillId()));
            job.getRequiredSkills().add(new JobRequiredSkill(
                    job, skill, input.mandatory() == null || input.mandatory(),
                    input.minProficiency() != null ? input.minProficiency() : Proficiency.BEGINNER
            ));
        }
    }

    private Map<UUID, Long> loadApplicantCounts(List<Job> jobs) {
        if (jobs.isEmpty()) {
            return Map.of();
        }
        List<UUID> jobIds = jobs.stream().map(Job::getId).toList();
        Map<UUID, Long> counts = new HashMap<>();
        for (Object[] row : applicationRepository.countByJobIds(jobIds)) {
            counts.put((UUID) row[0], (Long) row[1]);
        }
        return counts;
    }

    private JobSummaryDto toSummary(Job j, boolean bookmarked, boolean applied, long applicants) {
        List<RequiredSkillDto> skills = j.getRequiredSkills().stream().map(RequiredSkillDto::from).toList();
        return new JobSummaryDto(
                j.getId(), j.getTitle(), j.getSlug(), j.getLocation(),
                j.getWorkMode(), j.getJobType(), j.getSalaryMin(), j.getSalaryMax(), j.getCurrency(),
                j.getMinCgpa(), j.getMinExperienceYears(), j.getOpenings(), j.getStatus(),
                j.getApplicationDeadline(), j.getViewsCount(), applicants,
                j.getCompany().getId(), j.getCompany().getName(), j.getCompany().getIndustry(),
                j.getCompany().isVerified(), skills, bookmarked, applied, j.getCreatedAt()
        );
    }

    private JobDetailDto toDetail(Job j, boolean bookmarked, boolean applied, EligibilityEvaluation eligibility) {
        List<RequiredSkillDto> skills = j.getRequiredSkills().stream().map(RequiredSkillDto::from).toList();
        long applicants = applicationRepository.countByJobId(j.getId());
        return new JobDetailDto(
                j.getId(), j.getTitle(), j.getSlug(), j.getDescription(), j.getResponsibilities(),
                j.getLocation(), j.getWorkMode(), j.getJobType(),
                j.getSalaryMin(), j.getSalaryMax(), j.getCurrency(),
                j.getMinCgpa(), j.getMaxBacklogs(), j.getAllowedDegrees(), j.getGraduationYears(),
                j.getMinExperienceYears(), j.getOpenings(), j.getStatus(),
                j.getApplicationDeadline(), j.getViewsCount(), applicants,
                CompanyDto.from(j.getCompany()), j.getRecruiter().getUser().getFullName(),
                skills, bookmarked, applied, eligibility, j.getCreatedAt(), j.getUpdatedAt()
        );
    }

    // ---- DTOs ----
    public record RequiredSkillInput(
            @NotNull Long skillId,
            Boolean mandatory,
            Proficiency minProficiency
    ) {}

    public record JobRequest(
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 10000) String description,
            @Size(max = 6000) String responsibilities,
            @NotBlank @Size(max = 150) String location,
            @NotNull WorkMode workMode,
            @NotNull JobType jobType,
            @DecimalMin("0.0") BigDecimal salaryMin,
            @DecimalMin("0.0") BigDecimal salaryMax,
            @Size(max = 10) String currency,
            @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal minCgpa,
            @Min(0) @Max(20) Integer maxBacklogs,
            @Size(max = 500) String allowedDegrees,
            @Size(max = 200) String graduationYears,
            @DecimalMin("0.0") @DecimalMax("25.0") BigDecimal minExperienceYears,
            @Min(1) @Max(500) Integer openings,
            JobStatus status,
            Instant applicationDeadline,
            @Valid List<RequiredSkillInput> requiredSkills
    ) {}

    public record RequiredSkillDto(Long skillId, String skillName, String category, boolean mandatory, Proficiency minProficiency) {
        public static RequiredSkillDto from(JobRequiredSkill r) {
            return new RequiredSkillDto(r.getSkill().getId(), r.getSkill().getName(),
                    r.getSkill().getCategory(), r.isMandatory(), r.getMinProficiency());
        }
    }

    public record JobSummaryDto(
            UUID id, String title, String slug, String location, WorkMode workMode, JobType jobType,
            BigDecimal salaryMin, BigDecimal salaryMax, String currency, BigDecimal minCgpa,
            BigDecimal minExperienceYears, int openings, JobStatus status, Instant applicationDeadline,
            long viewsCount, long applicantsCount, UUID companyId, String companyName,
            String companyIndustry, boolean companyVerified, List<RequiredSkillDto> requiredSkills,
            boolean bookmarked, boolean applied, Instant createdAt
    ) {}

    public record JobDetailDto(
            UUID id, String title, String slug, String description, String responsibilities,
            String location, WorkMode workMode, JobType jobType, BigDecimal salaryMin, BigDecimal salaryMax,
            String currency, BigDecimal minCgpa, int maxBacklogs, String allowedDegrees, String graduationYears,
            BigDecimal minExperienceYears, int openings, JobStatus status, Instant applicationDeadline,
            long viewsCount, long applicantsCount, CompanyDto company, String recruiterName,
            List<RequiredSkillDto> requiredSkills, boolean bookmarked, boolean applied,
            EligibilityEvaluation eligibility, Instant createdAt, Instant updatedAt
    ) {}
}
