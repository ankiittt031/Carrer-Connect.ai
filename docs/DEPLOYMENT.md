# CareerConnect — Deployment Guide

## 1. Docker Compose (Single-Host / VM / EC2)

```bash
cp .env.example .env
# Edit .env with strong values for:
#   POSTGRES_PASSWORD
#   JWT_SECRET   (generate with: openssl rand -hex 32)
#   FRONTEND_URL & CORS_ALLOWED_ORIGINS

# Production stack (Postgres + Redis + Backend + Nginx Frontend)
docker compose up -d --build

# Optional local dev stack (also starts Mailpit SMTP inbox at :8025)
docker compose --profile dev up -d --build
```

Verify health:
```bash
curl http://localhost:8080/actuator/health
# Expected: {"status":"UP"}
```

## 2. Cloud PaaS Hosting (Render / Railway / Fly.io)

1. Provision managed **PostgreSQL 16** and **Redis 7**.
2. Deploy `backend/` using `backend/Dockerfile` with env vars from `.env.example` (`SPRING_PROFILES_ACTIVE=prod`, `TRUST_FORWARDED_HEADERS=true`, `SEED_DEMO_DATA=false`, `SWAGGER_ENABLED=false`).
3. Deploy `frontend/` using `frontend/Dockerfile` (passing build arg `VITE_API_BASE_URL=https://api.yourdomain.com/api/v1`) or host `frontend/dist/` on Vercel/Netlify with SPA fallback.
4. Set `CORS_ALLOWED_ORIGINS` and `FRONTEND_URL` on the backend to your exact frontend HTTPS origin.
5. For persistent resume uploads across container restarts on cloud PaaS, attach a persistent volume to `UPLOAD_DIR` (or add an S3-compatible storage adapter behind `FileStorageService`).

## 3. SMTP Email Credentials (Production)
Set `MAIL_ENABLED=true` and provide credentials from your email provider (SendGrid, AWS SES, Resend, or Gmail App Password):
- `MAIL_HOST`, `MAIL_PORT` (e.g., `587`)
- `MAIL_USERNAME`, `MAIL_PASSWORD`
- `MAIL_SMTP_AUTH=true`, `MAIL_STARTTLS=true`
- `MAIL_FROM=noreply@yourdomain.com`
