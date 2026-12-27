# CareerConnect — REST API Reference

Base URL: `/api/v1`  
Interactive OpenAPI/Swagger UI (enabled in `dev`/`local` or `SWAGGER_ENABLED=true`): `/swagger-ui.html`

## Response Envelope

Success responses:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2026-12-27T18:00:00Z"
}
```

Error responses (with correlation `requestId` matching `X-Request-Id` header):
```json
{
  "timestamp": "2026-12-27T18:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields",
  "path": "/api/v1/auth/register/student",
  "requestId": "c5d4...",
  "fieldErrors": { "email": "Please provide a valid email address" }
}
```

## Endpoint Groups

### Authentication (`/auth`)
- `POST /auth/register/student` — Public
- `POST /auth/register/recruiter` — Public (starts `PENDING` verification)
- `POST /auth/login` — Public
- `POST /auth/refresh` — Public (rotates refresh token)
- `POST /auth/logout` — Authenticated (revokes refresh token & blacklists access token `jti`)
- `GET /auth/me` — Authenticated
- `POST /auth/verify-email` — Public
- `POST /auth/resend-verification` — Public (neutral response)
- `POST /auth/forgot-password` — Public (neutral response)
- `POST /auth/reset-password` — Public
- `POST /auth/change-password` — Authenticated (revokes all refresh tokens)

### Student Profile & Resumes (`/students`, `/resumes`)
- `GET/PUT /students/me/profile` — `STUDENT`
- `GET /students/{studentId}` — Owner, `ADMIN`, or recruiter with an application from that student
- CRUD `/students/me/educations`, `/experiences`, `/projects`, `/skills` — `STUDENT`
- `GET /students/me/bookmarks` — `STUDENT`
- `POST /resumes` (multipart `file` PDF/DOCX ≤ 5 MB) — `STUDENT`
- `GET /resumes/me`, `PUT /resumes/{id}/primary`, `DELETE /resumes/{id}` — `STUDENT`
- `GET /resumes/{id}/download` — Owner, `ADMIN`, or authorized recruiter

### Jobs, Eligibility & Bookmarks (`/jobs`)
- `GET /jobs` (params: `query`, `location`, `workMode`, `jobType`, `salaryMin`, `experienceMax`, `skillIds`, `page`, `size`, `sortBy`, `sortDir`) — Public
- `GET /jobs/{id}` — Public for `ACTIVE`; Owner/`ADMIN` for non-ACTIVE
- `GET /jobs/{id}/eligibility` — `STUDENT`
- `POST /jobs` — Verified `RECRUITER`
- `PUT /jobs/{id}`, `PATCH /jobs/{id}/status`, `DELETE /jobs/{id}` — Owner or `ADMIN`
- `POST /jobs/{id}/bookmark`, `DELETE /jobs/{id}/bookmark` — `STUDENT`
- `POST /jobs/{id}/apply` — `STUDENT` (prevents duplicates with `409 Conflict`)
- `GET /jobs/{id}/applications` — Owner or `ADMIN`

### Applications & Interviews (`/applications`, `/interviews`)
- `GET /applications/me` — `STUDENT`
- `GET /applications/{id}`, `GET /applications/{id}/history` — Owner, Job Recruiter, or `ADMIN`
- `PATCH /applications/{id}/status`, `PATCH /applications/{id}/notes` — Job Recruiter or `ADMIN`
- `PATCH /applications/{id}/withdraw` — `STUDENT`
- `POST /applications/{id}/interviews` — Job Recruiter or `ADMIN`
- `GET /interviews/me` — Authenticated (role-scoped; `ADMIN` capped/ordered)
- `PUT /interviews/{id}` — Job Recruiter or `ADMIN`

### Recruiter (`/recruiters`), Companies (`/companies`), Skills (`/skills`), Notifications (`/notifications`), Reports (`/reports`)
- `GET/PUT /recruiters/me/profile`, `GET /recruiters/me/jobs`, `GET /recruiters/me/applications`, `GET /recruiters/me/candidates` — `RECRUITER`
- `GET /companies`, `GET /companies/{id}` — Public; `POST /companies` — `ADMIN`; `PUT /companies/{id}` — Owner `RECRUITER` / `ADMIN`
- `GET /skills` — Public (cached 6h); `POST /skills` — `ADMIN`
- `GET /notifications`, `GET /notifications/unread-count`, `PATCH /notifications/{id}/read`, `PATCH /notifications/read-all` — Authenticated
- `POST /reports` — Authenticated

### Analytics (`/analytics`) & Admin (`/admin`)
- `GET /analytics/public` — Public (cached 2m)
- `GET /analytics/student` — `STUDENT`
- `GET /analytics/recruiter` — `RECRUITER`
- `GET /analytics/admin` — `ADMIN` (cached 2m)
- `GET /admin/users`, `PATCH /admin/users/{id}/status` — `ADMIN`
- `GET /admin/recruiters`, `PATCH /admin/recruiters/{id}/verify` — `ADMIN`
- `PATCH /admin/companies/{id}/verify` — `ADMIN`
- `GET /admin/jobs` — `ADMIN` (all statuses including `DRAFT`/`PAUSED`/`CLOSED`/`EXPIRED`)
- `GET /admin/applications` — `ADMIN`
- `GET /admin/reports`, `PATCH /admin/reports/{id}` — `ADMIN`
- `GET /admin/audit-logs` — `ADMIN`
