# CareerConnect — Architecture Documentation

## 1. Layered Backend Architecture

The Spring Boot API (`com.careerconnect`) strictly separates HTTP transport, domain logic, security, persistence, and cross-cutting concerns:

| Package | Responsibility |
| --- | --- |
| `controller` | Thin REST endpoints (`/api/v1/...`), `@Valid` DTO binding, `@PreAuthorize` RBAC, `ApiResponse<T>` wrapping. Zero business logic. |
| `service` | Transactional business workflows, ownership/IDOR checks, cache annotations, audit & notification triggers. |
| `service.eligibility` | Composable Strategy Pattern (`EligibilityRule`) evaluating 6 eligibility rules independently. |
| `service.storage` | Secure file storage (`FileStorageService`) with magic-byte validation (`%PDF` / `PK..`), UUID names, and path-traversal protection. |
| `repository` | Spring Data JPA repositories & `JpaSpecificationExecutor` dynamic query builders. |
| `entity` | 22 normalized JPA entities with `BaseAuditableEntity` timestamps and UUID PKs. |
| `dto.request` / `dto.response` | Immutable Java 21 `record` DTOs — JPA entities never leak over HTTP. |
| `security` | Stateless `SecurityFilterChain`, `JwtService`, `JwtAuthenticationFilter`, `TokenBlacklistService` (Redis/in-memory), `RateLimitFilter`. |
| `exception` | Domain exceptions mapped consistently by `@RestControllerAdvice` (`GlobalExceptionHandler`) with correlation IDs. |
| `config` | `AppProperties`, `CacheConfig`, `OpenApiConfig`, `AsyncConfig`, `JpaAuditingConfig`, `DemoDataSeeder`. |

## 2. Authentication & Token Lifecycle

1. **Login / Register** issues:
   - Short-lived JWT Access Token (default 15 min) signed with HS256 and unique `jti`.
   - Cryptographically random opaque Refresh Token (default 7 days), stored SHA-256 hashed in `refresh_tokens`.
2. **Refresh Rotation**: `/api/v1/auth/refresh` revokes the used refresh token and issues a brand-new pair. On the frontend, Axios queues concurrent `401` requests while refreshing once.
3. **Logout**: Revokes the refresh token in DB and blacklists the active access token `jti` until expiry in Redis (or in-memory fallback).
4. **Password Reset**: Stores hashed opaque token with 1-hour expiry, sends neutral response regardless of email existence, and revokes all refresh tokens on completion.

## 3. Caching & Rate Limiting

- **Redis Cache (`CacheConfig`)**: Caches `skills` (6h TTL) and `analytics` (2m TTL), evicted on mutations (`@CacheEvict`). Gracefully falls back to `ConcurrentMapCacheManager` when `REDIS_ENABLED=false`.
- **Rate Limiter (`RateLimitFilter`)**: Per-IP minute-window limits with stricter caps on auth endpoints (`/login`, `/register`, `/forgot-password`, `/reset-password`), returning `429 Too Many Requests` and `Retry-After`.

## 4. Observability

- `CorrelationIdFilter` attaches `X-Request-Id` to every response and populates SLF4J MDC (`[req:%X{requestId}]`).
- `AuditService` records security, verification, application, and moderation actions in `audit_logs`.
- Spring Boot Actuator exposes `/actuator/health`, `/actuator/info`, and `/actuator/metrics`.
