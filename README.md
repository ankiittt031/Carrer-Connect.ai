<div align="center">

# CareerConnect

**Enterprise Job & University Placement Management Platform**

A full-stack, SaaS-grade campus recruitment system engineered with **Java 21, Spring Boot 3.4, Spring Security, PostgreSQL 16, Redis 7, React 18, TypeScript, Tailwind CSS, and Docker**.

![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?style=flat-square&logo=springboot)
![React](https://img.shields.io/badge/React-18-61DAFB?style=flat-square&logo=react)
![TypeScript](https://img.shields.io/badge/TypeScript-5.8-3178C6?style=flat-square&logo=typescript)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker)
![Tests](https://img.shields.io/badge/Tests-30%20Passing-10B981?style=flat-square)

[Quick Start](#-quick-start) · [Screenshots](#-screenshots) · [Architecture](#-architecture) · [API Docs](docs/API.md) · [Security](docs/SECURITY.md) · [Deployment](docs/DEPLOYMENT.md)

</div>

---

## Overview & Problem Statement

University placement cells typically coordinate hundreds of students, dozens of hiring partners, eligibility checks, and multi-round interviews using disconnected spreadsheets, emails, and ad-hoc forms.

**CareerConnect** replaces that fragmented workflow with a single secure, auditable, role-based platform uniting **Students**, **Recruiters**, and **Placement Cell Administrators** — built with production-oriented engineering practices rather than basic CRUD.

---

## Key Highlights

- **Rule-Based Eligibility Engine** — Strategy-pattern engine (`List<EligibilityRule>`) evaluating 6 criteria independently: *Minimum CGPA, Active Backlogs, Degree Program, Graduation Batch, Mandatory Technical Skills (with proficiency), and Experience*, returning exact explanations and persisting an immutable snapshot per application.
- **Application Lifecycle State Machine** — Strictly validates `APPLIED → UNDER_REVIEW → SHORTLISTED → INTERVIEW_SCHEDULED → SELECTED / REJECTED / WITHDRAWN` with timestamped `application_status_history` and database-level duplicate prevention (`UNIQUE(job_id, student_id)`).
- **Enterprise Authentication & Security** — BCrypt (strength 12), short-lived HS256 JWT access tokens + rotatable SHA-256 hashed refresh tokens, immediate logout revocation (Redis blacklist), `@PreAuthorize` RBAC + service-layer ownership (IDOR) guards, `@SafeHttpUrl` validation, trusted-proxy rate limiting, CSP/HSTS/`nosniff` headers, and magic-byte-validated PDF/DOCX resume uploads.
- **Real-Time Analytics & Performance** — Zero hardcoded metrics; Recharts dashboards backed by grouped JPQL projections (`findTrendRowsSince`), batch queries eliminating N+1 loops (`countByJobIds`, `findByStudentIdIn`), Redis cache-aside with explicit invalidation, and PostgreSQL `pg_trgm` GIN indexes (Flyway `V1`–`V3`).
- **Automated Workflows & Notifications** — In-app notifications + Gmail/SMTP async emails (verification, password reset, application confirmation, status updates, interview scheduling) and hourly idempotent 24-hour interview reminders (`reminder_sent_at`), plus 15-minute scheduled job expiration.
- **Modern Dual-Theme UI** — Linear/Stripe/Vercel-inspired design system with light & dark mode, route-level `React.lazy()` code splitting (`334 kB` main bundle), skeleton loaders, confirmation modals, error boundary, and responsive layout.

---

## Screenshots

### Landing Page (Light & Dark Themes)
| Light Mode | Dark Mode |
| :---: | :---: |
| ![Landing Light](docs/screenshots/01-landing-light.png) | ![Landing Dark](docs/screenshots/02-landing-dark.png) |

### Job Discovery & Live Eligibility Engine
| Search & Multi-Filter Jobs | Job Detail with Automated 6-Rule Eligibility Check |
| :---: | :---: |
| ![Jobs Discovery](docs/screenshots/03-jobs-discovery.png) | ![Job Detail & Eligibility](docs/screenshots/05-job-detail-eligibility.png) |

### Student Portal
| Student Overview Dashboard | Profile, Portfolio & Resume Manager |
| :---: | :---: |
| ![Student Dashboard](docs/screenshots/04-student-dashboard.png) | ![Student Profile](docs/screenshots/06-student-profile.png) |

| Application Tracker & History | Interview Schedule |
| :---: | :---: |
| ![Student Applications](docs/screenshots/07-student-applications.png) | ![Student Interviews](docs/screenshots/08-student-interviews.png) |

### Recruiter ATS & Candidate Directory
| Recruiter Analytics & Funnel | Applicants Pipeline & Interview Scheduling |
| :---: | :---: |
| ![Recruiter Dashboard](docs/screenshots/09-recruiter-dashboard.png) | ![Recruiter Applicants](docs/screenshots/10-recruiter-applicants.png) |

| Verified Candidate Directory Search | Account Settings & Email Verification |
| :---: | :---: |
| ![Recruiter Candidates](docs/screenshots/11-recruiter-candidates.png) | ![Settings](docs/screenshots/16-settings.png) |

### Admin / Placement Cell Governance
| Placement Analytics (Dark Mode) | Placement Analytics (Light Mode) |
| :---: | :---: |
| ![Admin Dashboard Dark](docs/screenshots/17-admin-dashboard-dark.png) | ![Admin Dashboard Light](docs/screenshots/12-admin-dashboard.png) |

| Job Moderation Console | Recruiter Verification Queue |
| :---: | :---: |
| ![Admin Job Moderation](docs/screenshots/13-admin-jobs-moderation.png) | ![Admin Recruiters](docs/screenshots/14-admin-recruiters.png) |

<p align="center">
  <img src="docs/screenshots/15-admin-audit-logs.png" alt="Admin Audit Logs Explorer" width="90%" />
  <br />
  <em>Immutable Audit Logs Explorer with actor, action, and entity filters</em>
</p>

---

## Architecture

```mermaid
flowchart LR
    Browser["React 18 SPA (TypeScript + Vite + TanStack Query)"]
    Nginx["Nginx (CSP + Gzip + Static Asset Caching)"]
    API["Spring Boot 3.4 REST API (/api/v1)"]
    Security["Filter Chain (CorrelationID + RateLimit + JWT + RBAC)"]
    Services["Domain Services + EligibilityEngine + StateMachine"]
    PG[("PostgreSQL 16 (Flyway V1–V3 + pg_trgm)")]
    Redis[("Redis 7 (Cache + Token Blacklist + Rate Limits)")]
    Storage["Resume Storage (PDF/DOCX Magic-Byte Checked)"]
    Mail["SMTP / Gmail / Mailpit (Async Emails & Reminders)"]

    Browser --> Nginx --> API
    API --> Security --> Services
    Services --> PG
    Services --> Redis
    Services --> Storage
    Services --> Mail
```

### Database ER Overview (22 Normalized Tables)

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

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Security 6, Spring Data JPA, Hibernate 6, Flyway, Bean Validation, JJWT 0.12.6, Springdoc OpenAPI |
| **Frontend** | React 18, TypeScript 5.8, Vite 6 (code-split), Tailwind CSS 3, React Router 7, TanStack Query 5, Recharts 2, Axios, Lucide Icons |
| **Database & Cache** | PostgreSQL 16 (`pg_trgm` GIN indexes), Redis 7 (cache-aside, JWT blacklist, rate limits), H2 (`local`/`test` profile fallback) |
| **DevOps & Testing** | Docker, Docker Compose, Nginx, GitHub Actions CI, JUnit 5, Mockito, MockMvc, `@DataJpaTest`, Vitest, React Testing Library |

---

## Project Structure

```text
├── backend/                     # Spring Boot 3.4 API + Flyway V1–V3 + multi-stage Dockerfile
│   └── src/main/java/com/careerconnect/
│       ├── config/              # AppProperties, Async, Cache, OpenAPI, Auditing, DemoDataSeeder
│       ├── controller/          # Thin REST controllers (/api/v1/...)
│       ├── dto/                 # Immutable Java 21 record DTOs
│       ├── entity/              # 22 JPA entities + BaseAuditableEntity
│       ├── enums/               # Domain status & role enums
│       ├── exception/           # Custom ApiException hierarchy + @RestControllerAdvice
│       ├── repository/          # Spring Data JPA + Specifications + batch queries
│       ├── security/            # JWT, RBAC, TokenBlacklist, RateLimitFilter, SecurityConfig
│       ├── service/             # Transactional services, EligibilityEngine, StateMachine, Storage
│       ├── util/                # CorrelationIdFilter, RequestIpUtil, SlugUtil, StringUtil, TokenHashUtil
│       └── validation/          # Custom @SafeHttpUrl validator
├── frontend/                    # React 18 + TS + Vite SPA + Nginx Dockerfile
│   └── src/
│       ├── components/          # Reusable UI primitives, ErrorBoundary, AppShell, PublicNavbar
│       ├── hooks/               # useAuth, useTheme, useToast, useDebounce
│       ├── lib/                 # Axios client w/ refresh queue, download helper, formatters
│       ├── pages/               # Landing, Auth, Jobs, Student, Recruiter, Admin, Shared
│       └── types/               # Strict TypeScript API contracts
├── docs/
│   ├── screenshots/             # 17 live UI screenshots
│   ├── ARCHITECTURE.md          # System layers, caching & observability
│   ├── DATABASE_SCHEMA.md       # Table specs, constraints & indexing
│   ├── API.md                   # Complete REST endpoint reference
│   ├── SECURITY.md              # Threat model & OWASP mitigations
│   ├── DEPLOYMENT.md            # Docker Compose & Cloud PaaS guide
│   └── DEMO_CREDENTIALS.md      # Local/dev seeded credentials
├── docker-compose.yml           # Postgres 16, Redis 7, Backend, Nginx Frontend (+ dev Mailpit)
├── .env.example                 # Documented environment variable template (zero secrets)
└── .github/workflows/ci.yml     # Automated Maven test + Vite build + Vitest CI
```

---

## Quick Start

### Option 1: Local Zero-Infra Dev Mode (H2 + Seeded Demo Data)

```bash
# Terminal 1 — Backend (http://localhost:8080)
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 2 — Frontend (http://localhost:5173)
cd frontend
npm install
npm run dev
```

- **Web App**: http://localhost:5173
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Health Check**: http://localhost:8080/actuator/health
- **H2 Console**: http://localhost:8080/h2-console *(JDBC URL: `jdbc:h2:mem:careerconnect_local`, user: `sa`, blank password)*

### Option 2: Full Stack with Docker Compose (PostgreSQL 16 + Redis 7 + Nginx)

```bash
cp .env.example .env
# Set strong values for POSTGRES_PASSWORD and JWT_SECRET (>= 32 chars)
docker compose --profile dev up --build
```

- **Web App**: http://localhost:3000
- **API Health**: http://localhost:8080/actuator/health
- **Mailpit Inbox**: http://localhost:8025

---

## Demo Credentials (`local` / `dev` Seeded Profile)

| Role | Email | Password | Highlights |
| --- | --- | --- | --- |
| **Student** | `aarav.sharma@uni.edu` | `Student@123` | B.Tech CSE 2026, CGPA 8.92, full portfolio & upcoming interview |
| **Student (Partial Eligibility)** | `kabir.singh@uni.edu` | `Student@123` | CGPA 7.15, 1 active backlog — great for testing rule explanations |
| **Recruiter (Verified)** | `priya.nair@apexcloud.dev` | `Recruiter@123` | Apex Cloud Systems — active Java, Full Stack & ML roles |
| **Recruiter (Pending)** | `neha.kapoor@novaai.dev` | `Recruiter@123` | Awaiting placement cell approval |
| **Admin (Placement Cell)** | `admin@careerconnect.dev` | `Admin@1234` | Full analytics, moderation, verification & audit logs |

*(See [docs/DEMO_CREDENTIALS.md](docs/DEMO_CREDENTIALS.md) for the complete list.)*

---

## Testing & Verification Status

| Suite | Command | Result |
| --- | --- | --- |
| **Backend** (Unit, `EligibilityEngine`, `StateMachine`, `FileStorage`, `RateLimit`, `InterviewReminder`, `@DataJpaTest`, Auth/Security/Workflow Integration) | `mvn -f backend/pom.xml test` | **19/19 passed** *(H2 `test` profile + unit tests)* |
| **Frontend** (TypeScript + Production Build + Vitest/RTL) | `npm --prefix frontend run build && npm --prefix frontend test` | **Build clean (`334 kB` main chunk), 11/11 passed** |
| **PostgreSQL 16 + Flyway V1–V3 + Redis 7 in Docker** | `docker compose up --build` | Configured (`docker compose config` valid); run with Docker Desktop active |

---

## Documentation

- [System Architecture](docs/ARCHITECTURE.md)
- [Database Schema & Indexing](docs/DATABASE_SCHEMA.md)
- [REST API Reference](docs/API.md)
- [Security Architecture](docs/SECURITY.md)
- [Deployment Guide](docs/DEPLOYMENT.md)
- [Demo Credentials](docs/DEMO_CREDENTIALS.md)

## Roadmap / Future Improvements

- `HttpOnly; SameSite=Lax` cookie transport for refresh tokens on same-site production deployments.
- S3 / Cloudflare R2 object storage adapter behind `FileStorageService`.
- Playwright browser E2E test suite integrated into GitHub Actions.
- Extract `EmailService` SMTP sender to eliminate Spring AOP `@Async` self-invocation on internal calls.

---

<div align="center">
Built to demonstrate production-grade Java Full Stack engineering with Spring Boot, PostgreSQL, Redis, React, and TypeScript.
</div>
