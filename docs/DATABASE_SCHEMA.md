# CareerConnect — Database Schema Documentation

Managed deterministically via **Flyway** (`backend/src/main/resources/db/migration/`):
- `V1__init_schema.sql`: All 22 tables, PKs, FKs, `CHECK` constraints, unique constraints, and composite indexes.
- `V2__seed_skills.sql`: Canonical catalog of 38 technical & CS skills.

## Core Table Groups

1. **Identity & Security**: `users`, `refresh_tokens`, `verification_tokens`, `password_reset_tokens`
2. **Student Portfolio**: `student_profiles`, `educations`, `experiences`, `projects`, `skills`, `student_skills`, `resumes`
3. **Employer & Jobs**: `companies`, `recruiter_profiles`, `jobs`, `job_required_skills`, `job_bookmarks`
4. **Recruitment Lifecycle**: `applications`, `application_status_history`, `interviews`
5. **Governance & Operations**: `notifications`, `content_reports`, `audit_logs`

## Key Integrity Guarantees

- **No Duplicate Applications**: `CONSTRAINT uq_application_job_student UNIQUE (job_id, student_id)`
- **Valid CGPA Bounds**: `CHECK (cgpa BETWEEN 0.00 AND 10.00)` on `student_profiles` and `jobs`
- **Valid Salary Ranges**: `CHECK (salary_max IS NULL OR salary_min IS NULL OR salary_max >= salary_min)`
- **No Duplicate Skills**: `UNIQUE (student_id, skill_id)` and `UNIQUE (job_id, skill_id)`
- **Enum Domain Checks**: `CHECK` constraints mirror Java enums for `role`, `status`, `work_mode`, `job_type`, `proficiency`, and `verification_status`.
- **UUID Public Keys**: Prevents sequential ID enumeration across external API endpoints.

## Indexing Strategy

- `idx_jobs_status_deadline` on `(status, application_deadline)` accelerates active listing & scheduled expiration queries.
- `idx_jobs_filters` on `(work_mode, job_type, location)` speeds up multi-facet search.
- `idx_student_profiles_eligibility` on `(degree, graduation_year, cgpa)` supports recruiter candidate filtering.
- `idx_applications_job_status` & `idx_applications_student_status` power ATS pipelines and dashboards.
- `idx_notifications_user_read` on `(user_id, is_read, created_at DESC)` serves unread badge counts and inbox pagination.
- `idx_audit_logs_created`, `idx_audit_logs_actor`, `idx_audit_logs_entity` enable fast admin investigations.
