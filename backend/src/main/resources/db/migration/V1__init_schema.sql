-- ============================================================
-- CAREERCONNECT — V1 Initial Relational Schema (PostgreSQL 16)
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. USERS
CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    role            VARCHAR(20)  NOT NULL CHECK (role IN ('STUDENT', 'RECRUITER', 'ADMIN')),
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    suspended       BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (email)
);
CREATE INDEX idx_users_role_enabled ON users (role, enabled);

-- 2. REFRESH TOKENS
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    device_info VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_tokens_user_revoked ON refresh_tokens (user_id, revoked);

-- 3. EMAIL VERIFICATION TOKENS
CREATE TABLE verification_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_verification_tokens_hash UNIQUE (token_hash)
);

-- 4. PASSWORD RESET TOKENS
CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_password_reset_tokens_hash UNIQUE (token_hash)
);

-- 5. SKILLS CATALOG
CREATE TABLE skills (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(80) NOT NULL,
    slug       VARCHAR(90) NOT NULL,
    category   VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_skills_slug UNIQUE (slug)
);
CREATE INDEX idx_skills_category ON skills (category);

-- 6. STUDENT PROFILES
CREATE TABLE student_profiles (
    id                  UUID PRIMARY KEY,
    user_id             UUID           NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    roll_number         VARCHAR(60),
    university          VARCHAR(180),
    degree              VARCHAR(80),
    branch              VARCHAR(120),
    graduation_year     INTEGER        CHECK (graduation_year BETWEEN 2000 AND 2040),
    cgpa                NUMERIC(4, 2)  CHECK (cgpa BETWEEN 0.00 AND 10.00),
    active_backlogs     INTEGER        NOT NULL DEFAULT 0 CHECK (active_backlogs >= 0),
    years_of_experience NUMERIC(4, 1)  NOT NULL DEFAULT 0.0 CHECK (years_of_experience >= 0.0),
    headline            VARCHAR(180),
    bio                 TEXT,
    phone               VARCHAR(30),
    location            VARCHAR(120),
    github_url          VARCHAR(255),
    linkedin_url        VARCHAR(255),
    portfolio_url       VARCHAR(255),
    placement_status    VARCHAR(30)    NOT NULL DEFAULT 'SEEKING'
                        CHECK (placement_status IN ('SEEKING', 'INTERVIEWING', 'PLACED', 'NOT_SEEKING')),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_student_profiles_user UNIQUE (user_id),
    CONSTRAINT uq_student_profiles_roll UNIQUE (roll_number)
);
CREATE INDEX idx_student_profiles_eligibility ON student_profiles (degree, graduation_year, cgpa);

-- 7. EDUCATIONS
CREATE TABLE educations (
    id              UUID PRIMARY KEY,
    student_id      UUID         NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    institution     VARCHAR(180) NOT NULL,
    degree          VARCHAR(100) NOT NULL,
    field_of_study  VARCHAR(120),
    start_date      DATE,
    end_date        DATE,
    grade           VARCHAR(40),
    description     TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_educations_student ON educations (student_id);

-- 8. EXPERIENCES
CREATE TABLE experiences (
    id              UUID PRIMARY KEY,
    student_id      UUID         NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    company_name    VARCHAR(150) NOT NULL,
    title           VARCHAR(150) NOT NULL,
    employment_type VARCHAR(40),
    location        VARCHAR(120),
    start_date      DATE         NOT NULL,
    end_date        DATE,
    is_current      BOOLEAN      NOT NULL DEFAULT FALSE,
    description     TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_experiences_student ON experiences (student_id);

-- 9. PROJECTS
CREATE TABLE projects (
    id          UUID PRIMARY KEY,
    student_id  UUID         NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    title       VARCHAR(150) NOT NULL,
    summary     TEXT         NOT NULL,
    tech_stack  VARCHAR(300),
    repo_url    VARCHAR(255),
    live_url    VARCHAR(255),
    start_date  DATE,
    end_date    DATE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_projects_student ON projects (student_id);

-- 10. STUDENT SKILLS
CREATE TABLE student_skills (
    id          UUID PRIMARY KEY,
    student_id  UUID        NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    skill_id    BIGINT      NOT NULL REFERENCES skills(id) ON DELETE RESTRICT,
    proficiency VARCHAR(20) NOT NULL DEFAULT 'INTERMEDIATE'
                CHECK (proficiency IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT')),
    years_used  NUMERIC(4, 1) NOT NULL DEFAULT 0.0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_student_skill UNIQUE (student_id, skill_id)
);
CREATE INDEX idx_student_skills_skill ON student_skills (skill_id);

-- 11. RESUMES
CREATE TABLE resumes (
    id                UUID PRIMARY KEY,
    student_id        UUID         NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename   VARCHAR(255) NOT NULL,
    content_type      VARCHAR(120) NOT NULL,
    file_size_bytes   BIGINT       NOT NULL CHECK (file_size_bytes > 0),
    is_primary        BOOLEAN      NOT NULL DEFAULT FALSE,
    uploaded_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_resumes_stored_filename UNIQUE (stored_filename)
);
CREATE INDEX idx_resumes_student_primary ON resumes (student_id, is_primary);

-- 12. COMPANIES
CREATE TABLE companies (
    id           UUID PRIMARY KEY,
    name         VARCHAR(180) NOT NULL,
    slug         VARCHAR(200) NOT NULL,
    industry     VARCHAR(100),
    website      VARCHAR(255),
    headquarters VARCHAR(150),
    size_range   VARCHAR(40),
    description  TEXT,
    logo_url     VARCHAR(255),
    verified     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_companies_slug UNIQUE (slug)
);
CREATE INDEX idx_companies_verified_industry ON companies (verified, industry);

-- 13. RECRUITER PROFILES
CREATE TABLE recruiter_profiles (
    id                  UUID PRIMARY KEY,
    user_id             UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    company_id          UUID        NOT NULL REFERENCES companies(id) ON DELETE RESTRICT,
    designation         VARCHAR(120),
    department          VARCHAR(100),
    phone               VARCHAR(30),
    linkedin_url        VARCHAR(255),
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    verified_by         UUID        REFERENCES users(id) ON DELETE SET NULL,
    verified_at         TIMESTAMPTZ,
    rejection_reason    VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_recruiter_profiles_user UNIQUE (user_id)
);
CREATE INDEX idx_recruiter_company_status ON recruiter_profiles (company_id, verification_status);

-- 14. JOBS
CREATE TABLE jobs (
    id                   UUID PRIMARY KEY,
    company_id           UUID           NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    recruiter_id         UUID           NOT NULL REFERENCES recruiter_profiles(id) ON DELETE RESTRICT,
    title                VARCHAR(180)   NOT NULL,
    slug                 VARCHAR(220)   NOT NULL,
    description          TEXT           NOT NULL,
    responsibilities     TEXT,
    location             VARCHAR(150)   NOT NULL,
    work_mode            VARCHAR(20)    NOT NULL CHECK (work_mode IN ('ONSITE', 'HYBRID', 'REMOTE')),
    job_type             VARCHAR(20)    NOT NULL CHECK (job_type IN ('FULL_TIME', 'INTERNSHIP', 'CONTRACT')),
    salary_min           NUMERIC(12, 2) CHECK (salary_min >= 0),
    salary_max           NUMERIC(12, 2) CHECK (salary_max >= 0),
    currency             VARCHAR(10)    NOT NULL DEFAULT 'INR',
    min_cgpa             NUMERIC(4, 2)  NOT NULL DEFAULT 0.00 CHECK (min_cgpa BETWEEN 0.00 AND 10.00),
    max_backlogs         INTEGER        NOT NULL DEFAULT 0 CHECK (max_backlogs >= 0),
    allowed_degrees      TEXT,
    graduation_years     TEXT,
    min_experience_years NUMERIC(4, 1)  NOT NULL DEFAULT 0.0 CHECK (min_experience_years >= 0.0),
    openings             INTEGER        NOT NULL DEFAULT 1 CHECK (openings >= 1),
    status               VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE'
                         CHECK (status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'CLOSED', 'EXPIRED')),
    application_deadline TIMESTAMPTZ,
    views_count          BIGINT         NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_jobs_salary_range CHECK (salary_max IS NULL OR salary_min IS NULL OR salary_max >= salary_min)
);
CREATE INDEX idx_jobs_status_deadline ON jobs (status, application_deadline);
CREATE INDEX idx_jobs_company_status ON jobs (company_id, status);
CREATE INDEX idx_jobs_filters ON jobs (work_mode, job_type, location);

-- 15. JOB REQUIRED SKILLS
CREATE TABLE job_required_skills (
    id              UUID PRIMARY KEY,
    job_id          UUID        NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    skill_id        BIGINT      NOT NULL REFERENCES skills(id) ON DELETE RESTRICT,
    mandatory       BOOLEAN     NOT NULL DEFAULT TRUE,
    min_proficiency VARCHAR(20) DEFAULT 'BEGINNER',
    CONSTRAINT uq_job_required_skill UNIQUE (job_id, skill_id)
);
CREATE INDEX idx_job_required_skills_skill ON job_required_skills (skill_id);

-- 16. JOB BOOKMARKS
CREATE TABLE job_bookmarks (
    id         UUID PRIMARY KEY,
    student_id UUID        NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    job_id     UUID        NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_job_bookmark UNIQUE (student_id, job_id)
);

-- 17. APPLICATIONS
CREATE TABLE applications (
    id                  UUID PRIMARY KEY,
    job_id              UUID          NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    student_id          UUID          NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    resume_id           UUID          REFERENCES resumes(id) ON DELETE SET NULL,
    cover_letter        TEXT,
    status              VARCHAR(30)   NOT NULL DEFAULT 'APPLIED'
                        CHECK (status IN ('APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW_SCHEDULED', 'SELECTED', 'REJECTED', 'WITHDRAWN')),
    eligibility_passed  BOOLEAN       NOT NULL,
    eligibility_score   NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    eligibility_summary TEXT,
    recruiter_notes     TEXT,
    applied_at          TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_application_job_student UNIQUE (job_id, student_id)
);
CREATE INDEX idx_applications_job_status ON applications (job_id, status);
CREATE INDEX idx_applications_student_status ON applications (student_id, status);

-- 18. APPLICATION STATUS HISTORY
CREATE TABLE application_status_history (
    id             UUID PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    from_status    VARCHAR(30),
    to_status      VARCHAR(30) NOT NULL,
    changed_by     UUID        REFERENCES users(id) ON DELETE SET NULL,
    note           VARCHAR(600),
    changed_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_app_history_application ON application_status_history (application_id, changed_at DESC);

-- 19. INTERVIEWS
CREATE TABLE interviews (
    id               UUID PRIMARY KEY,
    application_id   UUID         NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    recruiter_id     UUID         NOT NULL REFERENCES recruiter_profiles(id) ON DELETE RESTRICT,
    round_name       VARCHAR(120) NOT NULL,
    round_number     INTEGER      NOT NULL DEFAULT 1 CHECK (round_number >= 1),
    interview_type   VARCHAR(30)  NOT NULL CHECK (interview_type IN ('ONLINE', 'IN_PERSON', 'PHONE', 'TECHNICAL', 'HR')),
    scheduled_at     TIMESTAMPTZ  NOT NULL,
    duration_minutes INTEGER      NOT NULL DEFAULT 45 CHECK (duration_minutes BETWEEN 10 AND 480),
    meeting_link     VARCHAR(500),
    location         VARCHAR(255),
    status           VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED'
                     CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED', 'RESCHEDULED', 'NO_SHOW')),
    feedback         TEXT,
    rating           INTEGER      CHECK (rating BETWEEN 1 AND 5),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_interviews_application ON interviews (application_id, scheduled_at);
CREATE INDEX idx_interviews_recruiter ON interviews (recruiter_id, scheduled_at);

-- 20. NOTIFICATIONS
CREATE TABLE notifications (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type       VARCHAR(40)  NOT NULL,
    title      VARCHAR(180) NOT NULL,
    message    TEXT         NOT NULL,
    action_url VARCHAR(300),
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_notifications_user_read ON notifications (user_id, is_read, created_at DESC);

-- 21. CONTENT REPORTS
CREATE TABLE content_reports (
    id              UUID PRIMARY KEY,
    reporter_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    target_type     VARCHAR(20)  NOT NULL CHECK (target_type IN ('JOB', 'COMPANY', 'USER')),
    target_id       UUID         NOT NULL,
    reason          VARCHAR(150) NOT NULL,
    description     TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'OPEN'
                    CHECK (status IN ('OPEN', 'REVIEWING', 'RESOLVED', 'DISMISSED')),
    resolved_by     UUID         REFERENCES users(id) ON DELETE SET NULL,
    resolution_note VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at     TIMESTAMPTZ
);
CREATE INDEX idx_content_reports_status ON content_reports (status, created_at DESC);

-- 22. AUDIT LOGS
CREATE TABLE audit_logs (
    id          UUID PRIMARY KEY,
    actor_id    UUID         REFERENCES users(id) ON DELETE SET NULL,
    actor_email VARCHAR(255),
    actor_role  VARCHAR(30),
    action      VARCHAR(100) NOT NULL,
    entity_type VARCHAR(60)  NOT NULL,
    entity_id   VARCHAR(100),
    metadata    TEXT,
    ip_address  VARCHAR(64),
    user_agent  VARCHAR(300),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_id, created_at DESC);
CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);
