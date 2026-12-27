# CareerConnect — Security Architecture

## 1. Authentication & Session Controls
- **Password Hashing**: `BCryptPasswordEncoder(strength = 12)`.
- **Stateless JWT Access Tokens**: HS256 signed with env-injected secret (fail-fast check enforcing ≥ 256-bit / 32-byte key). Includes unique `jti`, `iss`, `uid`, `role`, and short 15-minute expiration.
- **Rotatable Refresh Tokens**: Cryptographically random opaque tokens stored **SHA-256 hashed** in `refresh_tokens`. Every refresh invalidates the previous token.
- **Immediate Logout Revocation**: Revokes the DB refresh token and blacklists the active access token `jti` in Redis (TTL = remaining token lifetime).
- **Password Change & Reset**: Verifies current password (for authenticated changes) or SHA-256 hashed 1-hour reset token, rotates BCrypt hash, and **revokes all refresh tokens** for that account.
- **Anti-Enumeration**: `/auth/forgot-password` and `/auth/resend-verification` always return neutral `200 OK` messages.

## 2. Authorization & OWASP Protections
- **Defense in Depth**: URL-level security rules + `@PreAuthorize` role annotations + explicit service-layer ownership checks (`assertCanManageJob`, `assertCanViewApplication`, `assertCanManage`).
- **Draft / Non-Active Job Isolation**: Non-owners and non-admins receive `404 Not Found` when attempting to read `DRAFT`, `PAUSED`, `CLOSED`, or `EXPIRED` postings by UUID.
- **Student PII Protection**: `GET /api/v1/students/{id}` denies recruiters unless the student has actually applied to one of that recruiter's jobs.
- **H2 Console Isolation**: `/h2-console/**` is disabled across all environments except explicit `local` profile (`app.security.h2-console-enabled=true`).
- **SQL Injection Prevention**: 100% parameterized Spring Data JPA / JPQL / Criteria Specifications.
- **URL Scheme / XSS Hardening**: Custom `@SafeHttpUrl` Bean Validation restricts all user-supplied links to `http://` or `https://` (blocks `javascript:` / `data:` URIs). Nginx sets a strict `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, and `Permissions-Policy`.
- **Trusted Proxy Rate Limiting**: `RateLimitFilter` enforces per-IP limits (Redis atomic counters in prod, in-memory fallback locally) and ignores client-supplied `X-Forwarded-For` headers unless `TRUST_FORWARDED_HEADERS=true`.
- **Hardened File Uploads**: `FileStorageService` enforces allowlisted extensions (`pdf`, `docx`), MIME type checks, **magic-byte verification** (`%PDF` / `PK\x03\x04`), 5 MB size cap, UUID stored filenames, canonical path normalization (blocks `../` traversal), and `X-Content-Type-Options: nosniff` downloads.

## 3. Token Storage Note
This SPA stores short-lived access tokens and refresh tokens in `localStorage` for clean cross-origin API compatibility alongside CSP + strict URL sanitization. For same-site production deployments, moving the refresh token into an `HttpOnly; Secure; SameSite=Lax` cookie further reduces XSS blast radius.
