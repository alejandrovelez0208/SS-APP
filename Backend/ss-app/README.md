# SS-App Backend

Spring Boot API for SS-App: authentication, profiles, catalogs, images, moderation and administration.

## Latest changes (02-12-2026)

- Admin profiles: paginated listing with filters and overview metrics, detail, status transitions, status audit history and bulk status updates.
- Photo moderation endpoints: list pending photos, approve or reject with reason.
- Public endpoints under `/api/public/profiles` for listing and detail, restricted to active and verified profiles.
- Flyway migrations: `V1` baseline schema and `V2` profile status audit; Hibernate now uses `ddl-auto=validate`.
- Springdoc OpenAPI and Swagger UI integrated, disabled by default and enabled through configuration.
- Configuration moved to environment variables; `.env` is loaded automatically when present and tests use H2 with the same migrations.
- Email delivery fixed: valid sender address, SMTP auto-detection, log fallback when SMTP is not configured, and `502` instead of a misleading `403` on delivery failures.
- Email verification remains enforced at login; verification tokens are cleared after use.
- Catalog and user directory endpoints now support server-side pagination, filtering and user overview metrics.
- Backend test suite added for auth, profiles, catalog, admin profile service and admin profile controller security.

### Email configuration

Create `Backend/ss-app/.env` from `.env.example`:

```env
MAIL_ENABLED=true
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-gmail-app-password
MAIL_FROM=your-email@gmail.com
```

For Gmail use an **App Password**, not the normal account password. If `MAIL_USERNAME` is empty, emails are written to the backend log (including the verification link) so local flows still work.

### Verification

- `.\mvnw.cmd clean test` → passing
- Application started against PostgreSQL with Flyway at version `V2`.
- Email flow verified locally: `signup → verification link in log → verify-email → login`.

### Data retention

- Refresh tokens: revoked/expired tokens are purged daily.
- Profile status and verification audits: purged after `AUDIT_RETENTION_DAYS` (default 365).
- Account deletion: removes tokens, member preferences, audits, profiles and account data immediately.
- Adjust `AUDIT_RETENTION_DAYS` and the account deletion policy per environment/legal requirements.

### Useful commands

```bash
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

## Changelog

**03-12-2026**: Server-side pagination and filters added for catalogs and users, with a user overview endpoint.
**03-12-2026**: Profile verification approval/rejection and verification history added for admins.
**03-12-2026**: Public profile photos now require moderation APPROVED and visibility PUBLIC.
**03-12-2026**: Authenticated account deletion added, with token and audit cleanup.
**03-12-2026**: Member accounts added with preferences, avatar endpoint and no public profile; Flyway V4/V5.
**03-12-2026**: Login lockout after failed attempts, password policy and 429 responses added.
**03-12-2026**: Refresh token reuse detection and scheduled cleanup added.
**03-12-2026**: Image uploads validated by MIME type and 5 MB limit.
**03-12-2026**: PostgreSQL Testcontainers integration test and Dockerfile added.
**03-12-2026**: Actuator health/metrics, request correlation IDs and scheduled audit retention added.
**03-12-2026**: Image dimension validation and storage cleanup on photo removal added.
**03-12-2026**: CSV export endpoint for admin profiles added.
**03-12-2026**: Public sitemap and scheduled orphan-image cleanup added.
**03-12-2026**: Image dimension validation and R2 cleanup on photo removal added.
**03-12-2026**: Subscription plans, account subscriptions, profile limits and multi-profile agency endpoints added.
**03-12-2026**: Email outbox with scheduled retries and log fallback added.
**04-12-2026**: Auth validation/normalization, global error handlers, admin subscription assignment and admin PUT/DELETE protection added.
**04-12-2026**: Moderator role, profile reports, report queue and per-user profile blocking added.
**07-12-2026**: New-account password policy re-enabled, profile text moderation added and report/block APIs wired.
**07-12-2026**: Per-profile update, completion, status and photo endpoints added for agencies.
**07-12-2026**: Unified moderation audit log, endpoint and admin page added.
**07-12-2026**: Identity verification foundation: private document storage, account/profile verification requests, consent records, admin review endpoints and 30-day document purge.
**07-12-2026**: Verification escalation, queue routing by threshold and admin review queue (list, detail, documents, decide).
**07-12-2026**: Consent revocation, profile transfers between accounts with approval/escalation, and suspended-account freeze.
**07-12-2026**: Didit integration (API v3): hosted verification sessions, signed webhook with HMAC validation and idempotency, provider status mapping.
**07-12-2026**: Local storage fallback for images and verification documents when R2 is not configured; `.env` import also works from the repo root.
**07-12-2026**: Verification reconciliation by polling, configurable expiry job, manual "refresh status" endpoint and explicit `ageVerified` flag.
**07-12-2026**: Explicit storage mode (`auto|r2|local`) with startup R2 bucket validation; removed the manual image-upload test endpoint and `MyRunner`.
**07-12-2026**: Recovered the original R2 credentials into `.env`, created the private verification bucket and validated image + document storage against Cloudflare.
**09-12-2026**: Phase 1 — zones, profile slugs, measurable contact clicks/views, canonical sitemap and absolute robots.
**09-12-2026**: Phase 2 backend — configurable plans, credit balance, boosts with featured ordering and admin credit grants.
**09-12-2026**: Contact guarantee — automatic credit refund for Pro profiles below 10 contact clicks in 30 days.
**09-12-2026**: Plan values now read from the `plan` table; manual payment orders with private proof upload and admin approval.
**09-12-2026**: Profile verification level (`NONE`, `AGE_VERIFIED`, `IDENTITY_VERIFIED`) with public badge.
**09-12-2026**: Public visibility now requires a non-NONE verification level.
**09-12-2026**: Manual document verification disabled (P0-6); legacy documents scheduled for purge.
**09-12-2026**: Age estimation endpoint (Didit `/v3/age-estimation/`) with 23/22 escalation and `AGE_VERIFIED` upgrade.
**09-12-2026**: Admin photos verification flag and public "Fotos verificadas" badge.
**09-12-2026**: Profile readiness endpoint explaining visibility blockers and required steps.
**03-12-2026**: Auth, profile, catalog and admin profile tests added; admin endpoints covered with MockMvc and role checks.
**02-12-2026**: Admin profile pagination endpoint and overview metrics implemented.
**02-12-2026**: Admin profile detail, status transitions and `complete` flag implemented.
**02-12-2026**: Profile photo upload, removal and cover endpoints implemented; `ProfileResponse` now includes photos.
**02-12-2026**: Email verification enforced at login and verification token cleared after use.
**02-12-2026**: CORS and frontend URL moved to environment variables.
**02-12-2026**: Profile status audit trail and endpoints for history, bulk status and photo moderation added.
**02-12-2026**: Public profile listing and detail endpoints added under `/api/public/profiles`.
**02-12-2026**: Flyway migrations added (baseline + profile status audit); Hibernate now validates the schema and tests share the production structure.
**02-12-2026**: Springdoc OpenAPI and Swagger UI integrated, enabled only through configuration.
**02-12-2026**: Email delivery fixed: valid sender address, `.env` loading, SMTP auto-detection and log fallback when SMTP is not configured.
**02-12-2026**: Public profile filters fixed on PostgreSQL (`lower(bytea)` error) and `/error` allowed so failures return their real status.
**14-nov-2026**:Profile pagination is implemented
**14-11-2026**: Admin profiles API contract.
**09-11-2026**: Changed are being implemented
**09-11-2026**: Delete botton in catalogs is implemented.
**04-11-2026**: Auth controller and services are being implemented.
**27-10-2026**: Email services and repositories is implemented.
**26-10-2026**: Interfaces and Services is being created
**26-10-2026**: Entity class are being created.
**23-10-2026**: Entities and enums are implemented
**20-10-2026**: API Service CloudflareR2 is being implemented in java
**12-09-2026**: Proyect package structure is improved.
**11-09-2026**: CatalogControllers and its functions is being implemented.