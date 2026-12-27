package com.careerconnect.service;

import com.careerconnect.entity.Education;
import com.careerconnect.entity.Experience;
import com.careerconnect.entity.Project;
import com.careerconnect.entity.Resume;
import com.careerconnect.entity.Skill;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.enums.Proficiency;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ConflictException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.EducationRepository;
import com.careerconnect.repository.ExperienceRepository;
import com.careerconnect.repository.ProjectRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.ResumeRepository;
import com.careerconnect.repository.SkillRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.StudentSkillRepository;
import com.careerconnect.security.UserPrincipal;
import com.careerconnect.util.StringUtil;
import com.careerconnect.validation.SafeHttpUrl;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class StudentProfileService {

    private final StudentProfileRepository studentProfileRepository;
    private final EducationRepository educationRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final ResumeRepository resumeRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ApplicationRepository applicationRepository;

    public StudentProfileService(
            StudentProfileRepository studentProfileRepository,
            EducationRepository educationRepository,
            ExperienceRepository experienceRepository,
            ProjectRepository projectRepository,
            StudentSkillRepository studentSkillRepository,
            SkillRepository skillRepository,
            ResumeRepository resumeRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            ApplicationRepository applicationRepository
    ) {
        this.studentProfileRepository = studentProfileRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.resumeRepository = resumeRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getMyProfile(UUID userId) {
        StudentProfile profile = getProfileByUserId(userId);
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfileForViewer(UUID studentId, UserPrincipal viewer) {
        StudentProfile profile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));

        boolean isOwner = profile.getUser().getId().equals(viewer.getId());
        boolean isAdmin = viewer.getRole().name().equals("ADMIN");
        boolean isAuthorizedRecruiter = false;
        if (viewer.getRole().name().equals("RECRUITER")) {
            // Privacy hardening: recruiters may only inspect full student PII for students who applied to their jobs
            isAuthorizedRecruiter = recruiterProfileRepository.findByUserId(viewer.getId())
                    .map(rp -> applicationRepository.hasStudentAppliedToRecruiter(studentId, rp.getId()))
                    .orElse(false);
        }

        if (!isOwner && !isAdmin && !isAuthorizedRecruiter) {
            throw new ForbiddenException("You are not authorized to view this student profile");
        }
        return toResponse(profile);
    }

    @Transactional
    public StudentProfileResponse updateProfile(UUID userId, UpdateStudentProfileRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        if (req.rollNumber() != null && !req.rollNumber().isBlank()) {
            String trimmedRoll = req.rollNumber().trim();
            if (!trimmedRoll.equalsIgnoreCase(profile.getRollNumber())
                    && studentProfileRepository.existsByRollNumberIgnoreCase(trimmedRoll)) {
                throw new ConflictException("Roll number is already registered to another student");
            }
            profile.setRollNumber(trimmedRoll);
        }
        profile.setUniversity(StringUtil.blankToNull(req.university()));
        profile.setDegree(StringUtil.blankToNull(req.degree()));
        profile.setBranch(StringUtil.blankToNull(req.branch()));
        profile.setGraduationYear(req.graduationYear());
        profile.setCgpa(req.cgpa());
        if (req.activeBacklogs() != null) profile.setActiveBacklogs(req.activeBacklogs());
        if (req.yearsOfExperience() != null) profile.setYearsOfExperience(req.yearsOfExperience());
        profile.setHeadline(StringUtil.blankToNull(req.headline()));
        profile.setBio(StringUtil.blankToNull(req.bio()));
        profile.setPhone(StringUtil.blankToNull(req.phone()));
        profile.setLocation(StringUtil.blankToNull(req.location()));
        profile.setGithubUrl(StringUtil.blankToNull(req.githubUrl()));
        profile.setLinkedinUrl(StringUtil.blankToNull(req.linkedinUrl()));
        profile.setPortfolioUrl(StringUtil.blankToNull(req.portfolioUrl()));
        if (req.placementStatus() != null) profile.setPlacementStatus(req.placementStatus());

        profile = studentProfileRepository.save(profile);
        return toResponse(profile);
    }

    // ---- Educations ----
    @Transactional
    public EducationDto addEducation(UUID userId, EducationRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Education edu = new Education();
        edu.setStudent(profile);
        applyEducation(edu, req);
        return EducationDto.from(educationRepository.save(edu));
    }

    @Transactional
    public EducationDto updateEducation(UUID userId, UUID id, EducationRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Education edu = educationRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education record not found"));
        applyEducation(edu, req);
        return EducationDto.from(educationRepository.save(edu));
    }

    @Transactional
    public void deleteEducation(UUID userId, UUID id) {
        StudentProfile profile = getProfileByUserId(userId);
        Education edu = educationRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education record not found"));
        educationRepository.delete(edu);
    }

    // ---- Experiences ----
    @Transactional
    public ExperienceDto addExperience(UUID userId, ExperienceRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Experience exp = new Experience();
        exp.setStudent(profile);
        applyExperience(exp, req);
        return ExperienceDto.from(experienceRepository.save(exp));
    }

    @Transactional
    public ExperienceDto updateExperience(UUID userId, UUID id, ExperienceRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Experience exp = experienceRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience record not found"));
        applyExperience(exp, req);
        return ExperienceDto.from(experienceRepository.save(exp));
    }

    @Transactional
    public void deleteExperience(UUID userId, UUID id) {
        StudentProfile profile = getProfileByUserId(userId);
        Experience exp = experienceRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience record not found"));
        experienceRepository.delete(exp);
    }

    // ---- Projects ----
    @Transactional
    public ProjectDto addProject(UUID userId, ProjectRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Project p = new Project();
        p.setStudent(profile);
        applyProject(p, req);
        return ProjectDto.from(projectRepository.save(p));
    }

    @Transactional
    public ProjectDto updateProject(UUID userId, UUID id, ProjectRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Project p = projectRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        applyProject(p, req);
        return ProjectDto.from(projectRepository.save(p));
    }

    @Transactional
    public void deleteProject(UUID userId, UUID id) {
        StudentProfile profile = getProfileByUserId(userId);
        Project p = projectRepository.findByIdAndStudentId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        projectRepository.delete(p);
    }

    // ---- Skills ----
    @Transactional
    public StudentSkillDto upsertSkill(UUID userId, StudentSkillRequest req) {
        StudentProfile profile = getProfileByUserId(userId);
        Skill skill = skillRepository.findById(req.skillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));

        StudentSkill ss = studentSkillRepository.findByStudentIdAndSkillId(profile.getId(), skill.getId())
                .orElseGet(() -> new StudentSkill(profile, skill, req.proficiency(), req.yearsUsed()));
        ss.setProficiency(req.proficiency() != null ? req.proficiency() : Proficiency.INTERMEDIATE);
        ss.setYearsUsed(req.yearsUsed() != null ? req.yearsUsed() : BigDecimal.ZERO);
        return StudentSkillDto.from(studentSkillRepository.save(ss));
    }

    @Transactional
    public void removeSkill(UUID userId, UUID studentSkillId) {
        StudentProfile profile = getProfileByUserId(userId);
        studentSkillRepository.deleteByIdAndStudentId(studentSkillId, profile.getId());
    }

    public StudentProfile getProfileByUserId(UUID userId) {
        return studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    public StudentProfileResponse toResponse(StudentProfile p) {
        List<EducationDto> educations = educationRepository.findByStudentIdOrderByStartDateDesc(p.getId())
                .stream().map(EducationDto::from).toList();
        List<ExperienceDto> experiences = experienceRepository.findByStudentIdOrderByStartDateDesc(p.getId())
                .stream().map(ExperienceDto::from).toList();
        List<ProjectDto> projects = projectRepository.findByStudentIdOrderByCreatedAtDesc(p.getId())
                .stream().map(ProjectDto::from).toList();
        List<StudentSkillDto> skills = studentSkillRepository.findByStudentId(p.getId())
                .stream().map(StudentSkillDto::from).toList();
        List<ResumeSummaryDto> resumes = resumeRepository.findByStudentIdOrderByUploadedAtDesc(p.getId())
                .stream().map(ResumeSummaryDto::from).toList();

        int completion = calculateCompletion(p, educations.size(), skills.size(), projects.size(), resumes.size());

        return new StudentProfileResponse(
                p.getId(), p.getUser().getId(), p.getUser().getFullName(), p.getUser().getEmail(),
                p.getRollNumber(), p.getUniversity(), p.getDegree(), p.getBranch(),
                p.getGraduationYear(), p.getCgpa(), p.getActiveBacklogs(), p.getYearsOfExperience(),
                p.getHeadline(), p.getBio(), p.getPhone(), p.getLocation(),
                p.getGithubUrl(), p.getLinkedinUrl(), p.getPortfolioUrl(),
                p.getPlacementStatus(), completion,
                educations, experiences, projects, skills, resumes,
                p.getUpdatedAt()
        );
    }

    private int calculateCompletion(StudentProfile p, int eduCount, int skillCount, int projCount, int resumeCount) {
        int score = 0;
        if (p.getDegree() != null && !p.getDegree().isBlank()) score += 10;
        if (p.getBranch() != null && !p.getBranch().isBlank()) score += 5;
        if (p.getUniversity() != null && !p.getUniversity().isBlank()) score += 10;
        if (p.getGraduationYear() != null) score += 10;
        if (p.getCgpa() != null) score += 10;
        if (p.getHeadline() != null && !p.getHeadline().isBlank()) score += 5;
        if (p.getBio() != null && !p.getBio().isBlank()) score += 5;
        if (p.getGithubUrl() != null || p.getLinkedinUrl() != null || p.getPortfolioUrl() != null) score += 5;
        if (eduCount > 0) score += 10;
        if (skillCount >= 3) score += 10;
        else if (skillCount > 0) score += 5;
        if (projCount > 0) score += 10;
        if (resumeCount > 0) score += 10;
        return Math.min(100, score);
    }

    private void applyEducation(Education edu, EducationRequest req) {
        if (req.startDate() != null && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("Education end date cannot be before start date");
        }
        edu.setInstitution(req.institution().trim());
        edu.setDegree(req.degree().trim());
        edu.setFieldOfStudy(StringUtil.blankToNull(req.fieldOfStudy()));
        edu.setStartDate(req.startDate());
        edu.setEndDate(req.endDate());
        edu.setGrade(StringUtil.blankToNull(req.grade()));
        edu.setDescription(StringUtil.blankToNull(req.description()));
    }

    private void applyExperience(Experience exp, ExperienceRequest req) {
        if (!req.current() && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("Experience end date cannot be before start date");
        }
        exp.setCompanyName(req.companyName().trim());
        exp.setTitle(req.title().trim());
        exp.setEmploymentType(StringUtil.blankToNull(req.employmentType()));
        exp.setLocation(StringUtil.blankToNull(req.location()));
        exp.setStartDate(req.startDate());
        exp.setEndDate(req.current() ? null : req.endDate());
        exp.setCurrent(req.current());
        exp.setDescription(StringUtil.blankToNull(req.description()));
    }

    private void applyProject(Project p, ProjectRequest req) {
        p.setTitle(req.title().trim());
        p.setSummary(req.summary().trim());
        p.setTechStack(StringUtil.blankToNull(req.techStack()));
        p.setRepoUrl(StringUtil.blankToNull(req.repoUrl()));
        p.setLiveUrl(StringUtil.blankToNull(req.liveUrl()));
        p.setStartDate(req.startDate());
        p.setEndDate(req.endDate());
    }

    // ---- DTOs ----
    public record UpdateStudentProfileRequest(
            @Size(max = 60) String rollNumber,
            @Size(max = 180) String university,
            @Size(max = 80) String degree,
            @Size(max = 120) String branch,
            @Min(2000) @Max(2040) Integer graduationYear,
            @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal cgpa,
            @Min(0) @Max(20) Integer activeBacklogs,
            @DecimalMin("0.0") @DecimalMax("30.0") BigDecimal yearsOfExperience,
            @Size(max = 180) String headline,
            @Size(max = 2000) String bio,
            @Size(max = 30) String phone,
            @Size(max = 120) String location,
            @SafeHttpUrl @Size(max = 255) String githubUrl,
            @SafeHttpUrl @Size(max = 255) String linkedinUrl,
            @SafeHttpUrl @Size(max = 255) String portfolioUrl,
            PlacementStatus placementStatus
    ) {}

    public record EducationRequest(
            @NotBlank @Size(max = 180) String institution,
            @NotBlank @Size(max = 100) String degree,
            @Size(max = 120) String fieldOfStudy,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 40) String grade,
            @Size(max = 1000) String description
    ) {}

    public record ExperienceRequest(
            @NotBlank @Size(max = 150) String companyName,
            @NotBlank @Size(max = 150) String title,
            @Size(max = 40) String employmentType,
            @Size(max = 120) String location,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            boolean current,
            @Size(max = 2000) String description
    ) {}

    public record ProjectRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 2000) String summary,
            @Size(max = 300) String techStack,
            @SafeHttpUrl @Size(max = 255) String repoUrl,
            @SafeHttpUrl @Size(max = 255) String liveUrl,
            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record StudentSkillRequest(
            @NotNull Long skillId,
            @NotNull Proficiency proficiency,
            @DecimalMin("0.0") @DecimalMax("25.0") BigDecimal yearsUsed
    ) {}

    public record EducationDto(UUID id, String institution, String degree, String fieldOfStudy,
                               LocalDate startDate, LocalDate endDate, String grade, String description) {
        public static EducationDto from(Education e) {
            return new EducationDto(e.getId(), e.getInstitution(), e.getDegree(), e.getFieldOfStudy(),
                    e.getStartDate(), e.getEndDate(), e.getGrade(), e.getDescription());
        }
    }

    public record ExperienceDto(UUID id, String companyName, String title, String employmentType, String location,
                                LocalDate startDate, LocalDate endDate, boolean current, String description) {
        public static ExperienceDto from(Experience e) {
            return new ExperienceDto(e.getId(), e.getCompanyName(), e.getTitle(), e.getEmploymentType(), e.getLocation(),
                    e.getStartDate(), e.getEndDate(), e.isCurrent(), e.getDescription());
        }
    }

    public record ProjectDto(UUID id, String title, String summary, String techStack, String repoUrl,
                             String liveUrl, LocalDate startDate, LocalDate endDate) {
        public static ProjectDto from(Project p) {
            return new ProjectDto(p.getId(), p.getTitle(), p.getSummary(), p.getTechStack(),
                    p.getRepoUrl(), p.getLiveUrl(), p.getStartDate(), p.getEndDate());
        }
    }

    public record StudentSkillDto(UUID id, Long skillId, String skillName, String skillSlug, String category,
                                  Proficiency proficiency, BigDecimal yearsUsed) {
        public static StudentSkillDto from(StudentSkill s) {
            return new StudentSkillDto(s.getId(), s.getSkill().getId(), s.getSkill().getName(),
                    s.getSkill().getSlug(), s.getSkill().getCategory(), s.getProficiency(), s.getYearsUsed());
        }
    }

    public record ResumeSummaryDto(UUID id, String originalFilename, String contentType,
                                   long fileSizeBytes, boolean primary, Instant uploadedAt) {
        public static ResumeSummaryDto from(Resume r) {
            return new ResumeSummaryDto(r.getId(), r.getOriginalFilename(), r.getContentType(),
                    r.getFileSizeBytes(), r.isPrimary(), r.getUploadedAt());
        }
    }

    public record StudentProfileResponse(
            UUID id, UUID userId, String fullName, String email,
            String rollNumber, String university, String degree, String branch,
            Integer graduationYear, BigDecimal cgpa, int activeBacklogs, BigDecimal yearsOfExperience,
            String headline, String bio, String phone, String location,
            String githubUrl, String linkedinUrl, String portfolioUrl,
            PlacementStatus placementStatus, int profileCompletion,
            List<EducationDto> educations, List<ExperienceDto> experiences,
            List<ProjectDto> projects, List<StudentSkillDto> skills, List<ResumeSummaryDto> resumes,
            Instant updatedAt
    ) {}
}
