-- ============================================================
-- CAREERCONNECT — V3 Performance Indexes & Interview Reminders
-- ============================================================

-- 1. Idempotent interview reminder tracking
ALTER TABLE interviews
    ADD COLUMN IF NOT EXISTS reminder_sent_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_interviews_pending_reminders
    ON interviews (status, scheduled_at)
    WHERE status = 'SCHEDULED' AND reminder_sent_at IS NULL;

-- 2. Trend analytics & sorting performance indexes
CREATE INDEX IF NOT EXISTS idx_applications_applied_at_status
    ON applications (applied_at DESC, status);

CREATE INDEX IF NOT EXISTS idx_jobs_salary_max
    ON jobs (salary_max DESC NULLS LAST);

CREATE INDEX IF NOT EXISTS idx_jobs_created_at_desc
    ON jobs (created_at DESC);

-- 3. Trigram GIN indexes for fast case-insensitive substring search (LIKE '%term%')
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX IF NOT EXISTS idx_jobs_title_trgm
    ON jobs USING gin (lower(title) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_companies_name_trgm
    ON companies USING gin (lower(name) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_users_fullname_trgm
    ON users USING gin (lower(full_name) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_users_email_trgm
    ON users USING gin (lower(email) gin_trgm_ops);
