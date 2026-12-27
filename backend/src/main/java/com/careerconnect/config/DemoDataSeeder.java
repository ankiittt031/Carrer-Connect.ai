package com.careerconnect.config;

import com.careerconnect.entity.Application;
import com.careerconnect.entity.ApplicationStatusHistory;
import com.careerconnect.entity.AuditLog;
import com.careerconnect.entity.Company;
import com.careerconnect.entity.ContentReport;
import com.careerconnect.entity.Education;
import com.careerconnect.entity.Experience;
import com.careerconnect.entity.Interview;
import com.careerconnect.entity.Job;
import com.careerconnect.entity.JobRequiredSkill;
import com.careerconnect.entity.Notification;
import com.careerconnect.entity.Project;
import com.careerconnect.entity.RecruiterProfile;
import com.careerconnect.entity.Skill;
import com.careerconnect.entity.StudentProfile;
import com.careerconnect.entity.StudentSkill;
import com.careerconnect.entity.User;
import com.careerconnect.enums.ApplicationStatus;
import com.careerconnect.enums.InterviewStatus;
import com.careerconnect.enums.InterviewType;
import com.careerconnect.enums.JobStatus;
import com.careerconnect.enums.JobType;
import com.careerconnect.enums.NotificationType;
import com.careerconnect.enums.PlacementStatus;
import com.careerconnect.enums.Proficiency;
import com.careerconnect.enums.ReportStatus;
import com.careerconnect.enums.ReportTargetType;
import com.careerconnect.enums.Role;
import com.careerconnect.enums.VerificationStatus;
import com.careerconnect.enums.WorkMode;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.ApplicationStatusHistoryRepository;
import com.careerconnect.repository.AuditLogRepository;
import com.careerconnect.repository.CompanyRepository;
import com.careerconnect.repository.ContentReportRepository;
import com.careerconnect.repository.EducationRepository;
import com.careerconnect.repository.ExperienceRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.repository.JobRepository;
import com.careerconnect.repository.NotificationRepository;
import com.careerconnect.repository.ProjectRepository;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.SkillRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.StudentSkillRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.util.SlugUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final EducationRepository educationRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final CompanyRepository companyRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final InterviewRepository interviewRepository;
    private final NotificationRepository notificationRepository;
    private final ContentReportRepository reportRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            UserRepository userRepository, SkillRepository skillRepository,
            StudentProfileRepository studentProfileRepository, EducationRepository educationRepository,
            ExperienceRepository experienceRepository, ProjectRepository projectRepository,
            StudentSkillRepository studentSkillRepository, CompanyRepository companyRepository,
            RecruiterProfileRepository recruiterProfileRepository, JobRepository jobRepository,
            ApplicationRepository applicationRepository, ApplicationStatusHistoryRepository historyRepository,
            InterviewRepository interviewRepository, NotificationRepository notificationRepository,
            ContentReportRepository reportRepository, AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.companyRepository = companyRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.interviewRepository = interviewRepository;
        this.notificationRepository = notificationRepository;
        this.reportRepository = reportRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase("admin@careerconnect.dev")) {
            return;
        }
        log.info("Seeding CareerConnect demo dataset (dev/local profile)...");

        Map<String, Skill> skills = seedSkills();

        // 1. Admin
        User admin = new User("admin@careerconnect.dev", passwordEncoder.encode("Admin@1234"), "Dr. Meera Kulkarni", Role.ADMIN);
        admin.setEmailVerified(true);
        admin = userRepository.save(admin);

        // 2. Companies
        Company apex = createCompany("Apex Cloud Systems", "Cloud Infrastructure", "Bengaluru, India", "1000-5000", "https://apexcloud.example.com", "Building resilient multi-region Kubernetes and distributed observability platforms.", true);
        Company verve = createCompany("Verve FinTech Labs", "Financial Technology", "Mumbai, India", "500-1000", "https://vervefintech.example.com", "Real-time payments infrastructure, fraud detection engines, and enterprise ledger APIs.", true);
        Company nova = createCompany("Nova AI Robotics", "Artificial Intelligence", "Hyderabad, India", "50-200", "https://novaai.example.com", "Applied computer vision and autonomous warehouse coordination software.", false);

        // 3. Recruiters
        RecruiterProfile rApex = createRecruiter("priya.nair@apexcloud.dev", "Priya Nair", apex, "Staff Technical Recruiter", VerificationStatus.VERIFIED, admin);
        RecruiterProfile rVerve = createRecruiter("vikram.rao@vervefintech.dev", "Vikram Rao", verve, "University Hiring Lead", VerificationStatus.VERIFIED, admin);
        createRecruiter("neha.kapoor@novaai.dev", "Neha Kapoor", nova, "Talent Partner", VerificationStatus.PENDING, null);

        // 4. Students
        StudentProfile s1 = createStudent("aarav.sharma@uni.edu", "Aarav Sharma", "CS2026-001", "National Institute of Technology", "B.Tech", "Computer Science", 2026, "8.92", 0, "1.0", "Full-Stack Java & React Engineer | Spring Boot Enthusiast", PlacementStatus.INTERVIEWING);
        StudentProfile s2 = createStudent("diya.patel@uni.edu", "Diya Patel", "CS2026-014", "National Institute of Technology", "B.Tech", "Information Technology", 2026, "9.34", 0, "0.5", "Backend Systems Engineer | Distributed Systems & Cloud", PlacementStatus.PLACED);
        StudentProfile s3 = createStudent("kabir.singh@uni.edu", "Kabir Singh", "CS2026-028", "National Institute of Technology", "B.Tech", "Computer Science", 2026, "7.15", 1, "0.0", "Frontend Developer | React & TypeScript", PlacementStatus.SEEKING);
        StudentProfile s4 = createStudent("ishita.bose@uni.edu", "Ishita Bose", "CS2025-042", "National Institute of Technology", "M.Tech", "Data Science", 2025, "8.61", 0, "1.5", "ML & Python Engineer | Production Analytics", PlacementStatus.SEEKING);
        StudentProfile s5 = createStudent("arjun.menon@uni.edu", "Arjun Menon", "CS2026-055", "National Institute of Technology", "MCA", "Computer Applications", 2026, "8.18", 0, "0.5", "Java Backend Developer | Microservices & SQL", PlacementStatus.SEEKING);

        // Add student details for primary demo student (Aarav)
        addStudentSkill(s1, skills.get("java"), Proficiency.ADVANCED, "2.5");
        addStudentSkill(s1, skills.get("spring-boot"), Proficiency.ADVANCED, "2.0");
        addStudentSkill(s1, skills.get("react"), Proficiency.INTERMEDIATE, "1.5");
        addStudentSkill(s1, skills.get("typescript"), Proficiency.INTERMEDIATE, "1.0");
        addStudentSkill(s1, skills.get("postgresql"), Proficiency.INTERMEDIATE, "1.5");
        addStudentSkill(s1, skills.get("docker"), Proficiency.INTERMEDIATE, "1.0");
        addStudentSkill(s1, skills.get("dsa"), Proficiency.ADVANCED, "3.0");

        Education edu1 = new Education();
        edu1.setStudent(s1);
        edu1.setInstitution("National Institute of Technology");
        edu1.setDegree("B.Tech");
        edu1.setFieldOfStudy("Computer Science & Engineering");
        edu1.setStartDate(LocalDate.of(2022, 8, 1));
        edu1.setEndDate(LocalDate.of(2026, 5, 30));
        edu1.setGrade("8.92 CGPA");
        educationRepository.save(edu1);

        Experience exp1 = new Experience();
        exp1.setStudent(s1);
        exp1.setCompanyName("CloudScale Technologies");
        exp1.setTitle("Software Engineering Intern");
        exp1.setEmploymentType("Internship");
        exp1.setLocation("Bengaluru (Hybrid)");
        exp1.setStartDate(LocalDate.of(2025, 5, 1));
        exp1.setEndDate(LocalDate.of(2025, 7, 31));
        exp1.setDescription("Designed Spring Boot REST APIs reducing checkout p95 latency by 34%. Added JUnit 5 & Mockito test coverage to 86%.");
        experienceRepository.save(exp1);

        Project proj1 = new Project();
        proj1.setStudent(s1);
        proj1.setTitle("Distributed Rate Limiter Service");
        proj1.setSummary("Built a token-bucket API gateway rate limiter using Java 21, Spring Boot, and Redis Lua scripts supporting 12k req/sec.");
        proj1.setTechStack("Java 21, Spring Boot, Redis, Docker, PostgreSQL");
        proj1.setRepoUrl("https://github.com/example/rate-limiter");
        projectRepository.save(proj1);

        // Other students' skills
        for (String k : List.of("java", "spring-boot", "microservices", "postgresql", "redis", "docker", "aws", "dsa")) {
            addStudentSkill(s2, skills.get(k), Proficiency.ADVANCED, "2.0");
        }
        for (String k : List.of("react", "typescript", "javascript", "tailwind-css")) {
            addStudentSkill(s3, skills.get(k), Proficiency.INTERMEDIATE, "1.0");
        }
        for (String k : List.of("python", "machine-learning", "tensorflow", "sql", "postgresql")) {
            addStudentSkill(s4, skills.get(k), Proficiency.ADVANCED, "2.0");
        }
        for (String k : List.of("java", "spring-boot", "sql", "postgresql", "git")) {
            addStudentSkill(s5, skills.get(k), Proficiency.INTERMEDIATE, "1.0");
        }

        // 5. Jobs
        Job j1 = createJob(rApex, "Backend Software Engineer — Java & Spring Boot",
                "Join Apex Cloud's core platform engineering team building high-throughput control-plane services in Java 21 and Spring Boot.",
                "Design clean REST APIs\nOptimize PostgreSQL queries and Redis caching\nParticipate in code reviews and architecture RFCs",
                "Bengaluru, India", WorkMode.HYBRID, JobType.FULL_TIME, "1600000", "2400000", "7.50", 0, "B.Tech,M.Tech,MCA", "2025,2026", "0.0", 6,
                List.of(skills.get("java"), skills.get("spring-boot"), skills.get("postgresql")), true);

        Job j2 = createJob(rApex, "Full Stack Engineer (React + Java)",
                "Own customer-facing observability dashboards and real-time API pipelines for enterprise SRE teams.",
                "Build responsive React + TypeScript interfaces\nDevelop scalable Spring Boot APIs\nWrite automated integration and E2E tests",
                "Remote, India", WorkMode.REMOTE, JobType.FULL_TIME, "1400000", "2100000", "7.00", 0, "B.Tech,M.Tech", "2026", "0.0", 4,
                List.of(skills.get("react"), skills.get("typescript"), skills.get("java")), true);

        Job j3 = createJob(rVerve, "Software Engineer — Payments Core",
                "Build ultra-reliable transaction processing ledgers and low-latency settlement microservices powering millions of daily transactions.",
                "Implement idempotent payment workflows\nMaintain 99.99% API availability\nMonitor SLIs/SLOs and distributed traces",
                "Mumbai, India", WorkMode.ONSITE, JobType.FULL_TIME, "1800000", "2800000", "8.00", 0, "B.Tech,M.Tech", "2026", "0.5", 5,
                List.of(skills.get("java"), skills.get("spring-boot"), skills.get("microservices"), skills.get("redis")), true);

        Job j4 = createJob(rVerve, "Platform Engineering Intern",
                "6-month paid engineering internship working directly with staff engineers on CI/CD automation, Kubernetes, and internal developer platforms.",
                "Automate Docker/Kubernetes deployment workflows\nBuild internal tooling in Python or Java\nContribute production PRs from week one",
                "Pune, India", WorkMode.HYBRID, JobType.INTERNSHIP, "600000", "900000", "6.50", 0, "B.Tech,MCA", "2026,2027", "0.0", 8,
                List.of(skills.get("docker"), skills.get("git")), false);

        Job j5 = createJob(rApex, "Data & ML Engineer",
                "Develop anomaly detection pipelines and real-time feature stores for cloud cost and reliability optimization.",
                "Build production Python ML pipelines\nCollaborate with backend teams to serve models at low latency",
                "Hyderabad, India", WorkMode.HYBRID, JobType.FULL_TIME, "1500000", "2300000", "7.50", 0, "B.Tech,M.Tech", "2025,2026", "1.0", 3,
                List.of(skills.get("python"), skills.get("machine-learning"), skills.get("sql")), true);

        // 6. Applications spanning multiple months for realistic analytics charts
        Instant now = Instant.now();
        Application a1 = createApplication(j1, s1, ApplicationStatus.INTERVIEW_SCHEDULED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(12)), rApex.getUser());
        createApplication(j2, s1, ApplicationStatus.SHORTLISTED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(25)), rApex.getUser());
        createApplication(j3, s2, ApplicationStatus.SELECTED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(45)), rVerve.getUser());
        createApplication(j1, s2, ApplicationStatus.SELECTED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(75)), rApex.getUser());
        createApplication(j2, s3, ApplicationStatus.UNDER_REVIEW, false, "66.67", "Missing required skill: Java. Active backlogs limit exceeded.", now.minus(Duration.ofDays(10)), rApex.getUser());
        createApplication(j5, s4, ApplicationStatus.SHORTLISTED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(38)), rApex.getUser());
        createApplication(j1, s5, ApplicationStatus.APPLIED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(5)), s5.getUser());
        createApplication(j4, s3, ApplicationStatus.REJECTED, false, "83.33", "Active backlogs limit check did not pass.", now.minus(Duration.ofDays(95)), rVerve.getUser());
        createApplication(j3, s5, ApplicationStatus.UNDER_REVIEW, false, "66.67", "Missing required skills: Microservices, Redis.", now.minus(Duration.ofDays(120)), rVerve.getUser());
        createApplication(j4, s1, ApplicationStatus.SELECTED, true, "100.00", "All 6 eligibility checks passed.", now.minus(Duration.ofDays(140)), rVerve.getUser());

        // 7. Interviews
        Interview int1 = new Interview();
        int1.setApplication(a1);
        int1.setRecruiter(rApex);
        int1.setRoundName("Technical Round 1 — Core Java & System Design");
        int1.setRoundNumber(1);
        int1.setInterviewType(InterviewType.TECHNICAL);
        int1.setScheduledAt(now.plus(Duration.ofDays(2)));
        int1.setDurationMinutes(60);
        int1.setMeetingLink("https://meet.example.com/apex-java-round1");
        int1.setStatus(InterviewStatus.SCHEDULED);
        interviewRepository.save(int1);

        // 8. Notifications
        notificationRepository.save(new Notification(s1.getUser(), NotificationType.INTERVIEW_SCHEDULED,
                "Interview Scheduled — Apex Cloud Systems",
                "Technical Round 1 has been scheduled for Backend Software Engineer.", "/student/interviews"));
        notificationRepository.save(new Notification(s1.getUser(), NotificationType.APPLICATION_STATUS_CHANGED,
                "Shortlisted for Full Stack Engineer",
                "Congratulations! Apex Cloud Systems shortlisted your application.", "/student/applications"));
        notificationRepository.save(new Notification(rApex.getUser(), NotificationType.NEW_APPLICANT,
                "New applicant received",
                "Arjun Menon applied to Backend Software Engineer — Java & Spring Boot.", "/recruiter/jobs/" + j1.getId() + "/applicants"));

        // 9. Sample Report & Audit Logs
        ContentReport report = new ContentReport();
        report.setReporter(s3.getUser());
        report.setTargetType(ReportTargetType.JOB);
        report.setTargetId(j5.getId());
        report.setReason("Salary range clarification needed");
        report.setDescription("Please confirm whether the listed package includes joining bonus or base salary only.");
        report.setStatus(ReportStatus.OPEN);
        reportRepository.save(report);

        AuditLog al = new AuditLog();
        al.setActor(admin);
        al.setActorEmail(admin.getEmail());
        al.setActorRole(admin.getRole().name());
        al.setAction("DEMO_DATASET_INITIALIZED");
        al.setEntityType("SYSTEM");
        al.setEntityId("bootstrap");
        al.setMetadata("{\"companies\":3,\"students\":5,\"jobs\":5}");
        auditLogRepository.save(al);

        log.info("Demo dataset seeded successfully.");
    }

    private Map<String, Skill> seedSkills() {
        List<String[]> catalog = List.of(
                new String[]{"Java", "java", "BACKEND"},
                new String[]{"Spring Boot", "spring-boot", "BACKEND"},
                new String[]{"Spring Security", "spring-security", "BACKEND"},
                new String[]{"Hibernate", "hibernate", "BACKEND"},
                new String[]{"Node.js", "node-js", "BACKEND"},
                new String[]{"Python", "python", "BACKEND"},
                new String[]{"Go", "go", "BACKEND"},
                new String[]{"REST APIs", "rest-apis", "BACKEND"},
                new String[]{"Microservices", "microservices", "ARCHITECTURE"},
                new String[]{"System Design", "system-design", "ARCHITECTURE"},
                new String[]{"React", "react", "FRONTEND"},
                new String[]{"TypeScript", "typescript", "FRONTEND"},
                new String[]{"JavaScript", "javascript", "FRONTEND"},
                new String[]{"Tailwind CSS", "tailwind-css", "FRONTEND"},
                new String[]{"PostgreSQL", "postgresql", "DATABASE"},
                new String[]{"MySQL", "mysql", "DATABASE"},
                new String[]{"MongoDB", "mongodb", "DATABASE"},
                new String[]{"Redis", "redis", "DATABASE"},
                new String[]{"SQL", "sql", "DATABASE"},
                new String[]{"Docker", "docker", "DEVOPS"},
                new String[]{"Kubernetes", "kubernetes", "DEVOPS"},
                new String[]{"AWS", "aws", "CLOUD"},
                new String[]{"Git", "git", "TOOLS"},
                new String[]{"Data Structures & Algorithms", "dsa", "CORE_CS"},
                new String[]{"Machine Learning", "machine-learning", "DATA_AI"},
                new String[]{"TensorFlow", "tensorflow", "DATA_AI"},
                new String[]{"JUnit", "junit", "TESTING"},
                new String[]{"Mockito", "mockito", "TESTING"}
        );
        Map<String, Skill> map = new HashMap<>();
        for (String[] item : catalog) {
            Skill skill = skillRepository.findBySlug(item[1])
                    .orElseGet(() -> skillRepository.save(new Skill(item[0], item[1], item[2])));
            map.put(item[1], skill);
        }
        return map;
    }

    private Company createCompany(String name, String industry, String hq, String size, String web, String desc, boolean verified) {
        Company c = new Company(name, SlugUtil.toSlug(name));
        c.setIndustry(industry);
        c.setHeadquarters(hq);
        c.setSizeRange(size);
        c.setWebsite(web);
        c.setDescription(desc);
        c.setVerified(verified);
        return companyRepository.save(c);
    }

    private RecruiterProfile createRecruiter(String email, String name, Company company, String designation, VerificationStatus status, User verifiedBy) {
        User u = new User(email, passwordEncoder.encode("Recruiter@123"), name, Role.RECRUITER);
        u.setEmailVerified(true);
        u = userRepository.save(u);
        RecruiterProfile rp = new RecruiterProfile(u, company);
        rp.setDesignation(designation);
        rp.setVerificationStatus(status);
        if (status == VerificationStatus.VERIFIED) {
            rp.setVerifiedBy(verifiedBy);
            rp.setVerifiedAt(Instant.now().minus(Duration.ofDays(30)));
        }
        return recruiterProfileRepository.save(rp);
    }

    private StudentProfile createStudent(String email, String name, String roll, String uni, String degree, String branch,
                                         int gradYear, String cgpa, int backlogs, String exp, String headline, PlacementStatus status) {
        User u = new User(email, passwordEncoder.encode("Student@123"), name, Role.STUDENT);
        u.setEmailVerified(true);
        u = userRepository.save(u);
        StudentProfile sp = new StudentProfile(u);
        sp.setRollNumber(roll);
        sp.setUniversity(uni);
        sp.setDegree(degree);
        sp.setBranch(branch);
        sp.setGraduationYear(gradYear);
        sp.setCgpa(new BigDecimal(cgpa));
        sp.setActiveBacklogs(backlogs);
        sp.setYearsOfExperience(new BigDecimal(exp));
        sp.setHeadline(headline);
        sp.setLocation("Bengaluru, India");
        sp.setPlacementStatus(status);
        return studentProfileRepository.save(sp);
    }

    private void addStudentSkill(StudentProfile sp, Skill skill, Proficiency prof, String yrs) {
        if (skill != null) {
            studentSkillRepository.save(new StudentSkill(sp, skill, prof, new BigDecimal(yrs)));
        }
    }

    private Job createJob(RecruiterProfile recruiter, String title, String desc, String resp, String loc,
                          WorkMode mode, JobType type, String salMin, String salMax, String minCgpa, int maxBacklogs,
                          String degrees, String years, String minExp, int openings, List<Skill> reqSkills, boolean mandatory) {
        Job j = new Job();
        j.setCompany(recruiter.getCompany());
        j.setRecruiter(recruiter);
        j.setTitle(title);
        j.setSlug(SlugUtil.toUniqueSlug(title));
        j.setDescription(desc);
        j.setResponsibilities(resp);
        j.setLocation(loc);
        j.setWorkMode(mode);
        j.setJobType(type);
        j.setSalaryMin(new BigDecimal(salMin));
        j.setSalaryMax(new BigDecimal(salMax));
        j.setCurrency("INR");
        j.setMinCgpa(new BigDecimal(minCgpa));
        j.setMaxBacklogs(maxBacklogs);
        j.setAllowedDegrees(degrees);
        j.setGraduationYears(years);
        j.setMinExperienceYears(new BigDecimal(minExp));
        j.setOpenings(openings);
        j.setStatus(JobStatus.ACTIVE);
        j.setApplicationDeadline(Instant.now().plus(Duration.ofDays(45)));
        j = jobRepository.save(j);
        for (Skill s : reqSkills) {
            if (s != null) {
                j.getRequiredSkills().add(new JobRequiredSkill(j, s, mandatory, Proficiency.BEGINNER));
            }
        }
        return jobRepository.save(j);
    }

    private Application createApplication(Job job, StudentProfile student, ApplicationStatus status,
                                          boolean eligible, String score, String summary, Instant appliedAt, User changedBy) {
        Application a = new Application();
        a.setJob(job);
        a.setStudent(student);
        a.setStatus(status);
        a.setEligibilityPassed(eligible);
        a.setEligibilityScore(new BigDecimal(score));
        a.setEligibilitySummary(summary);
        a.setAppliedAt(appliedAt);
        a = applicationRepository.save(a);

        historyRepository.save(new ApplicationStatusHistory(a, null, ApplicationStatus.APPLIED, student.getUser(), "Application submitted"));
        if (status != ApplicationStatus.APPLIED) {
            historyRepository.save(new ApplicationStatusHistory(a, ApplicationStatus.APPLIED, status, changedBy, "Moved to " + status.name()));
        }
        return a;
    }
}
