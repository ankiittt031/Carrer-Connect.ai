# CAREERCONNECT — Enterprise Job & University Placement Management Platform

> Production-ready SaaS recruitment and university placement platform built with **Java 21, Spring Boot 3.4, Spring Security, PostgreSQL 16, Redis 7, React 18, TypeScript, Vite, Tailwind CSS, and Docker**.

---

## Problem Statement

University placement cells typically juggle spreadsheets, disconnected email threads, and ad-hoc Google Forms to coordinate hundreds of students, dozens of employers, eligibility rules, and multi-round interviews. **CareerConnect** replaces that fragmented workflow with a single secure, auditable, role-based platform uniting Students, Recruiters, and Placement Administrators.

---

## Main Features

- **Authentication & Enterprise Security**: BCrypt (12), short-lived JWT access tokens + rotatable SHA-256 hashed refresh tokens, immediate logout revocation (Redis blacklist), RBAC (`STUDENT`, `RECRUITER`, `ADMIN`), ownership/IDOR enforcement, email verification & resend, forgot/reset/change password, trusted-proxy rate limiting, `@SafeHttpUrl` XSS protection, CSP/HSTS headers, and magic-byte-validated file uploads.
- **Rule-Based Eligibility Engine**: Strategy-pattern engine evaluating 6 rules (CGPA, backlogs, degree, graduation year, mandatory skills w/ proficiency, experience) with exact rule-by-rule explanations and auditable application snapshots.
- **Application Lifecycle State Machine**: Enforces `APPLIED → UNDER_REVIEW → SHORTLISTED → INTERVIEW_SCHEDULED → SELECTED / REJECTED / WITHDRAWN` with immutable timestamped history and database-enforced duplicate prevention (`UNIQUE(job_id, student_id)`).
- **Student Portal**: Academic/contact profile, education, experience, project portfolio, technical skills, secure PDF/DOCX resume manager, advanced job search, bookmarks, eligibility preview, application timeline, interview schedule, notifications, and account settings.
- **Recruiter Portal**: Admin-verified onboarding, company profile management, job creation/editing with eligibility criteria, ATS applicants pipeline with cover-letter/candidate drawer and private notes, multi-round interview scheduling with feedback & automated 24h reminders, and candidate directory search.
- **Admin / Placement Cell Console**: Real-time Recharts analytics (zero hardcoded metrics), recruiter & company verification queues, **job moderation** across all statuses, user suspend/restore controls, application monitoring, content report moderation, and immutable audit log explorer.

---

## Architecture Diagram

```mermaid
flowchart LR
    Browser["React 18 SPA (TS + Vite + TanStack Query)"]
    Nginx["Nginx (CSP + Gzip + Static Assets)"]
    API["Spring Boot 3.4 API (/api/v1)"]
    Security["Security Chain (JWT + RBAC + RateLimit + MDC RequestId)"]
    Services["Domain Services + EligibilityEngine + StateMachine"]
    PG[("PostgreSQL 16 (Flyway V1–V3 + pg_trgm)")]
    Redis[("Redis 7 (Cache + Blacklist + Rate Limits)")]
    Storage["Resume Storage (PDF/DOCX Magic-Byte Checked)"]
    Mail["SMTP / Mailpit (Async Reminders & Alerts)"]

    Browser --> Nginx --> API
    API --> Security --> Services
    Services --> PG
    Services --> Redis
    Services --> Storage
    Services --> Mail
```

---

## Database ER Diagram (Core Entities)

```mermaid
erDiagram
    users ||--o| student_profiles : has
    users ||--o| recruiter_profiles : has
    users ||--o{ refresh_tokens : owns
    users ||--o{ notifications : receives
    users ||--o{ audit_logs : triggers
    student_profiles ||--o{ educations : has
    student_profiles ||--o{ experiences : has
    student_profiles ||--o{ projects : has
    student_profiles ||--o{ student_skills : lists
    skills ||--o{ student_skills : referenced
    student_profiles ||--o{ resumes : uploads
    companies ||--o{ recruiter_profiles : employs
    companies ||--o{ jobs : posts
    jobs ||--o{ job_required_skills : requires
    skills ||--o{ job_required_skills : referenced
    jobs ||--o{ applications : receives
    student_profiles ||--o{ applications : submits
    applications ||--o{ application_status_history : logs
    applications ||--o{ interviews : schedules
```

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Security 6, Spring Data JPA, Hibernate, Flyway, Bean Validation, JJWT, Springdoc OpenAPI |
| **Frontend** | React 18, TypeScript, Vite 6 (route-level code splitting), Tailwind CSS, React Router 7, TanStack Query 5, Recharts, Axios |
| **Data & Cache** | PostgreSQL 16 (`pg_trgm` GIN indexes), Redis 7 (cache-aside, token blacklist, rate limits), H2 (`local`/`test` fallback) |
| **DevOps & QA** | Docker, Docker Compose, Nginx, GitHub Actions CI, JUnit 5, Mockito, MockMvc, `@DataJpaTest`, Vitest, React Testing Library |

---

## Folder Structure

```text
├── backend/                  # Spring Boot 3.4 API + Flyway V1–V3 + Dockerfile
├── frontend/                 # React 18 + TypeScript + Vite + Nginx Dockerfile
├── docs/
│   ├── ARCHITECTURE.md       # Layered design, caching, observability
│   ├── DATABASE_SCHEMA.md    # 22-table PostgreSQL schema & indexing
│   ├── API.md                # Complete REST API contract
│   ├── SECURITY.md           # Threat model & OWASP controls
│   ├── DEPLOYMENT.md         # Docker Compose & Cloud PaaS guide
│   └── DEMO_CREDENTIALS.md   # Seeded dev/local accounts
├── docker-compose.yml        # Full stack (Postgres, Redis, Backend, Frontend, optional Mailpit)
├── .env.example              # Environment variable template (zero secrets)
└── .github/workflows/ci.yml  # Automated backend & frontend CI pipeline
```

---

## Quick Start

### 1. Docker Compose (Production-Like Stack)
```bash
cp .env.example .env
# Set strong POSTGRES_PASSWORD and JWT_SECRET (>= 32 chars) in .env
docker compose --profile dev up --build
```
- **UI**: http://localhost:3000
- **API**: http://localhost:8080/actuator/health (`{"status":"UP"}`)
- **Mailpit**: http://localhost:8025

### 2. Local Development (Zero Docker Needed via `local` H2 Profile)
```bash
# Terminal 1 — Backend (seeds demo data automatically)
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 2 — Frontend (proxies /api -> localhost:8080)
cd frontend && npm install && npm run dev
```
- **UI**: http://localhost:5173
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **H2 Console**: http://localhost:8080/h2-console

---

## Running Tests

```bash
# Backend: unit, EligibilityEngine, StateMachine, FileStorage, RateLimit, Reminders, JPA & full integration tests
cd backend && mvn test

# Frontend: TypeScript check, Vite production bundle, Vitest + React Testing Library
cd frontend && npm run build && npm test
```

---

## Documentation Links
- [System Architecture](docs/ARCHITECTURE.md)
- [Database Schema & Optimization](docs/DATABASE_SCHEMA.md)
- [API Reference](docs/API.md)
- [Security Architecture](docs/SECURITY.md)
- [Deployment Guide](docs/DEPLOYMENT.md)
- [Demo Credentials](docs/DEMO_CREDENTIALS.md)

## Future Improvements
- HttpOnly cookie refresh-token transport for same-site production deployments.
- S3 / Cloudflare R2 object storage implementation behind `FileStorageService`.
- Playwright browser end-to-end test suite in CI.
- Add application screenshots under `docs/screenshots/`.
