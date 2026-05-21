# HAMS Platform — Enterprise Hardening Changes

This document lists every change made to bring the HAMS platform up to enterprise standards. Changes are grouped by concern.

---

## 1. Secrets & configuration externalization

All hard-coded credentials, JWT secret, and email password were removed. Every service now reads sensitive values from environment variables.

### New files
- **`.env.example`** — template for all required env vars (DB, JWT, internal-gateway HMAC, mail, CORS, login throttling).
- **`.gitignore`** — excludes `.env`, build output, IDE files, logs, uploads.

### Modified `application.properties` / `application.yml`
- `hams-auth/src/main/resources/application.properties`
- `hams-medical/src/main/resources/application.properties`
- `doctor-schedule-service/src/main/resources/application.properties`
- `appointment-scheduling-service/src/main/resources/application.properties`
- `notification-service/src/main/resources/application.properties`
- `profile-management-service/src/main/resources/application.properties`
- `hams-discovery/src/main/resources/application.properties`
- `hams-gateway/src/main/resources/application.yml`

What changed in each:
- DB url/user/password → `${DB_*_URL}` / `${DB_USERNAME}` / `${DB_PASSWORD}`
- `spring.jpa.hibernate.ddl-auto` → `${JPA_DDL_AUTO:validate}` (was `create` in appointment service — would drop tables on every restart; was `update` in others)
- JWT secret → `${JWT_SECRET}`
- Internal-gateway HMAC secret → `${INTERNAL_GATEWAY_SECRET}`
- Mail credentials → `${MAIL_USERNAME}` / `${MAIL_PASSWORD}` / `${MAIL_HOST}` / `${MAIL_PORT}`
- CORS allowed origins → `${ALLOWED_ORIGINS:...}` (no more wildcard)
- Eureka self-preservation now defaults to `true` for production safety
- Actuator exposure cut from `health,info,metrics,env,beans,mappings,loggers` → `health,info` only; non-public actuators require ADMIN role
- HikariCP pool sizing + leak detection added to every service
- JPA `show-sql` set to `false`, `open-in-view` set to `false`
- Feign default timeouts (3 s connect, 5 s read) added everywhere
- Resilience4j circuit breaker + retry config added to appointment and notification services

---

## 2. Cross-cutting security (`hams-common`)

### New files
- **`hams-common/src/main/java/com/cts/hams/security/GatewayHmacSigner.java`** — computes / verifies HMAC-SHA256 over `userId|role|email|timestamp` using the shared `INTERNAL_GATEWAY_SECRET`. Constant-time compare. 5-min clock-skew window.
- **`hams-common/src/main/java/com/cts/hams/security/SecurityUtils.java`** — `currentUserId()`, `isAdmin/Doctor/Patient()`, `assertSelfOrAdmin(...)`, `assertDoctorSelfOrAdmin(...)` for ownership checks.

### Rewritten files
- **`hams-common/src/main/java/com/cts/hams/security/HeaderAuthFilter.java`**
  - Old behaviour: trusted any request whose `X-Internal-Gateway` header equalled the literal string `"hams-gateway"` — trivially spoofable by anyone with network access to a service port.
  - New behaviour: requires the gateway-signed envelope (`X-Internal-Signature` + 4 identity headers) and verifies HMAC against `INTERNAL_GATEWAY_SECRET`. Anonymous requests (no signature) pass through so public endpoints still work; Spring Security enforces `permitAll`/`authenticated` rules on top.
- **`hams-common/src/main/java/com/cts/hams/security/SecurityConfig.java`**
  - Added security headers: `X-Frame-Options: DENY`, `Strict-Transport-Security`, `Referrer-Policy: no-referrer`, `X-Content-Type-Options: nosniff`.
  - `/actuator/**` (other than `health`/`info`) now requires ADMIN.
  - Public read-only routes narrowed to `/api/slots/available` / `/api/slots/available/**` only.

---

## 3. Gateway (`hams-gateway`)

### Rewritten
- **`hams-gateway/src/main/java/com/cts/hams/gateway/filter/JwtAuthenticationFilter.java`**
  - Strips any client-supplied `X-Auth-*` / `X-Internal-*` headers before processing — prevents header smuggling.
  - Validates JWT issuer (`requireIssuer`) in addition to signature/expiry.
  - Computes HMAC-SHA256 over the identity envelope and stamps `X-Internal-Signature` + `X-Internal-Timestamp` so downstream `HeaderAuthFilter` can verify.
  - Fail-closed if `JWT_SECRET` or `INTERNAL_GATEWAY_SECRET` not configured.
- **`hams-gateway/src/main/resources/application.yml`**
  - Externalized JWT + HMAC secrets.
  - Replaced wildcard CORS with explicit `allowedOriginPatterns` from env var.
  - Added `DedupeResponseHeader` to avoid double CORS headers.

---

## 4. `hams-auth` — full overhaul

### New files
- **`security/TokenBlacklist.java`** — in-memory JTI revocation cache with periodic GC. Drop-in interface for Redis backing in production.
- **`service/LoginThrottlingService.java`** — per-email failed-attempt counter; locks account for `auth.login.lockout-minutes` after `auth.login.max-attempts` failures.
- **`exception/AuthException.java`**, **`exception/AccountLockedException.java`** — typed exceptions replacing the old broad `RuntimeException`.
- **`dto/RefreshRequest.java`** — DTO for refresh-token grant.

### Rewritten
- **`security/JwtUtil.java`**
  - Validates `JWT_SECRET` at startup (must decode to ≥ 32 bytes for HS256).
  - Adds `iss`, `jti`, `type` claims; emits separate access (15 min default) and refresh (7 day) tokens.
  - `parse()` requires issuer; old `getUserId/Role/Email` retained.
- **`security/JwtFilter.java`**
  - Type check (`type=access` only for access).
  - Blacklist check (rejects revoked JTIs).
  - Returns `401` cleanly on bad token instead of swallowing.
- **`service/AuthService.java`**
  - Email normalised to lower-case before lookup/hashing.
  - **Generic error message** ("Invalid email or password") regardless of whether the email exists or password is wrong — prevents account enumeration.
  - Constant-time-ish behaviour: hashes a dummy value when user not found so timing doesn't leak existence.
  - Login throttling (`LoginThrottlingService`).
  - Audit logs at `AUDIT` prefix for every login attempt, registration, refresh, logout.
  - `refresh(...)` rotates the refresh token (revokes old JTI).
  - `logout(...)` revokes the access JTI.
  - Returns access + refresh + `expiresInMs` in response.
- **`controller/AuthController.java`**
  - New endpoints: `POST /auth/refresh`, `POST /auth/logout`.
  - `register` now returns `201 Created`.
- **`config/SecurityConfig.java`**
  - BCrypt strength raised from default (10) to **12**.
  - HSTS, frame-options, referrer-policy headers added.
  - `/actuator/**` other than `health`/`info` requires ADMIN.
  - `/auth/refresh` permitAll.
- **`exception/GlobalExceptionHandler.java`**
  - Specific handlers for `AuthException` (401) and `AccountLockedException` (423).
  - Generic `Exception` no longer leaks `ex.getMessage()` to clients.
- **`dto/RegisterRequest.java`**
  - Stronger password rule: 8+ chars with upper / lower / digit / special.
  - Self-registration restricted to `PATIENT`/`DOCTOR`. Admin accounts must be provisioned by an existing admin (closes privilege-escalation hole).
  - Phone number regex.
- **`dto/AuthResponse.java`** — now carries `accessToken`, `refreshToken`, `expiresInMs`.

---

## 5. `doctor-schedule-service` — concurrency + IDOR fixes

### Rewritten
- **`model/Slot.java`**
  - Added `@Version` for optimistic locking.
  - Added `updatedAt`, `@PreUpdate` hook.
  - Added composite indexes on `(doctor_id, slot_date, status)`, `status`, `held_by_patient_id`.
- **`repository/SlotRepository.java`**
  - Added `findByIdForUpdate(...)` with `@Lock(PESSIMISTIC_WRITE)` — used by every state-transition method to serialize concurrent hold/book/cancel.
- **`service/SlotServiceImpl.java`**
  - All transitions (`holdSlot`, `markSlotAsBooked`, `cancelSlot`, `blockSlot`) now use the pessimistic lock — eliminates the double-booking race.
  - `blockSlot(slotId, doctorId)` now requires the doctor to own the slot.
  - Hold-expiry logic releases slot back to AVAILABLE if hold has lapsed.
  - Past-time check added to `holdSlot`.
  - Service no longer annotated `@Transactional` at class level — explicit per-method `@Transactional`/`@Transactional(readOnly = true)`.
- **`controller/SlotController.java`**
  - **`/{slotId}/{patientId}/book` and `/cancel` removed** (the commented-out `@PreAuthorize` allowed any anon user to book any slot for any patient).
  - New endpoints: `PUT /{slotId}/book`, `PUT /{slotId}/cancel`, `PUT /{slotId}/hold` — patientId derived from JWT via `SecurityUtils.currentUserIdLong()`.
  - Internal-only `/{slotId}/{patientId}/book-internal` for ADMIN service-to-service use.
  - All endpoints now have `@PreAuthorize`.
  - `createSlot` / `createSlots` enforce doctor self-or-admin.
  - `blockSlot` requires the doctor to be the slot owner.
- **`exception/GlobalExceptionHandler.java`**
  - 404 for `SlotNotFoundException`, 409 for business-state conflicts, 403 for unauthorized access, 409 for `OptimisticLockingFailureException` with retry message, 400 for validation, 500 generic with no message leak.

---

## 6. `appointment-scheduling-service` — saga + IDOR + Feign hardening

### New files
- **`client/SlotClientFallback.java`** — circuit-breaker fallback. **Fails closed**: refuses to pretend a slot is available when slot service is down (prevents double-booking under partial outage).
- **`client/NotificationClientFallback.java`** — drops notification on outage, logs intent (TODO outbox in production).

### Rewritten
- **`entity/Appointment.java`** — added `@Version`, `createdAt`/`updatedAt`, indexes on `(patient_id, status)`, `(doctor_id, status)`, `(slot_id, status)`, `appointment_date`.
- **`repository/AppointmentRepository.java`** — `findByPatientId` / `findByDoctorId` now `Page<>`-returning.
- **`client/SlotClient.java`** — switched to the new (patientId-derived-from-JWT) endpoints `/hold`, `/book`, `/cancel`. `@FeignClient(... fallback = SlotClientFallback.class)`.
- **`client/NotificationClient.java`** — `@FeignClient(... fallback = NotificationClientFallback.class)`.
- **`config/FeignConfig.java`** — forwards the gateway-signed envelope (5 headers) instead of stamping the spoofable `X-Internal-Gateway` literal.
- **`service/AppointmentServiceImpl.java`**
  - **PatientId now ALWAYS read from JWT** via `SecurityUtils.currentUserId()`, never from request body.
  - Hold-then-book saga: hold slot → save appointment → confirm booking. Failures roll back via `safeReleaseSlot(...)` so the system is never left half-committed.
  - Pre-check `existsBySlotIdAndStatus(...)` to reject duplicate bookings.
  - Reschedule / cancel verify caller owns the appointment (`assertOwnerOrAdmin`).
  - `getById` blocks doctors from viewing other doctors' appointments.
  - `getByPatient` / `getByDoctor` return `Page<>` with default size 20.
- **`controller/AppointmentController.java`** — Pageable on list endpoints; returns `201` on create.
- **`exception/GlobalExceptionHandler.java`** — handles `AccessDeniedException` (403), `OptimisticLockingFailureException` (409), generic `Exception` returns generic message (no `ex.getMessage()` leak).
- **`pom.xml`** — added `spring-cloud-starter-circuitbreaker-resilience4j`.

---

## 7. `hams-medical` — IDOR + file-upload hardening

### New
- **`config/FeignConfig.java`** — forwards both the signed envelope and the original `Authorization` header on Feign calls.

### Rewritten
- **`model/MedicalHistory.java`**
  - `@Version`, `updatedAt`, indexes on `(PatientID, DateOfVisit)`, `(DoctorID, DateOfVisit)`, `AppointmentID`.
  - `orphanRemoval = true` on documents collection.
- **`service/MedicalHistoryService.java`**
  - Every method now checks ownership via `SecurityUtils`. Patient sees only own; doctor sees only their own records; admin sees all.
  - New `loadAndAssertReadable(historyId)` shared helper enforces the rule.
  - Audit log for create/update/delete.
  - `@Transactional(readOnly = true)` on read methods.
- **`service/MedicalDocumentService.java`**
  - All methods route ownership through `MedicalHistoryService.loadAndAssertReadable(...)` — patient cannot grab another patient's documents by guessing `documentId`.
  - Doctor can upload only to their own records; only owning doctor (or admin) can delete.
- **`service/FileStorageService.java`**
  - Magic-number sniffing (PDF, PNG, JPEG headers) — defends against MIME spoofing.
  - Filename is replaced with `UUID + safe-extension` — no caller-controlled filename ever touches disk.
  - Stored value is just the safe filename; download path resolution rejects anything that escapes the upload dir.
  - File size enforced both via Spring multipart limit and explicit check.
  - Stream closed via try-with-resources (was leaking).
- **`controller/MedicalDocumentController.java`**
  - Download response is `attachment` (not `inline`) and adds `X-Content-Type-Options: nosniff` so browsers can't render an uploaded HTML/SVG as script.
  - Filename in `Content-Disposition` is sanitized.
- **`client/AuthClient.java`** — no longer requires `@RequestHeader` arguments (FeignConfig forwards the envelope automatically).
- **`exception/GlobalExceptionHandler.java`** — `AccessDeniedException` → 403, `OptimisticLockingFailureException` → 409, generic returns generic message; no `ex.getMessage()` leak.

---

## 8. `profile-management-service` — IDOR + CORS + pagination

### Rewritten
- **`patientprofile/service/PatientProfileService.java`**, **`doctorprofile/service/DoctorProfileService.java`**
  - Patient self-or-admin enforcement on every read/update/deactivate.
  - Doctor self-or-admin on every doctor-profile mutation.
  - `getAllProfiles(Pageable)` replaces the dump-everything `findAll()`.
  - Audit logs on create/update/deactivate.
- **`patientprofile/controller/PatientProfileController.java`**, **`doctorprofile/controller/DoctorProfileController.java`**, **`doctorprofile/controller/SpecialisationController.java`**
  - **Removed `@CrossOrigin(origins = "*")`** on all three (CORS is now handled centrally at the gateway with explicit allowed origins).
  - `Pageable` on `getAllProfiles`.
  - Doctor profile listing extended to PATIENT (browse for booking).
- **`exception/GlobalExceptionHandler.java`** — adds `AccessDeniedException` (403), `OptimisticLockingFailureException` (409); generic `Exception` no longer leaks `ex.getMessage()`.

---

## 9. `notification-service` — IDOR, pagination, fallback, batching

### Rewritten
- **`config/FeignConfig.java`** — forwards the signed envelope.
- **`controller/NotificationController.java`**
  - Per-patient and per-doctor endpoints now check ownership (`SecurityUtils.assertSelfOrAdmin`/`assertDoctorSelfOrAdmin`) — patient can no longer read or mark-read another patient's notifications.
  - All listing endpoints now `Page<>`-returning with default size 20.
- **`service/NotificationServiceImpl.java`** / **`service/NotificationService.java`**
  - List methods return `Page<>` rather than unbounded `List<>`.
  - Profile lookups wrapped — outages no longer block notification creation.
  - `markAllAsRead` now uses a single batched `@Modifying @Query UPDATE` (was N+1 fetch-then-save).
- **`repository/NotificationRepository.java`** — added `markAllReadForPatient` / `markAllReadForDoctor` JPQL `UPDATE` queries; pagination on list queries.
- **`service/EmailService.java`** — recipient PII no longer logged at INFO (was leaking patient/doctor email).
- **`client/ProfileClientFallback.java`** — placeholder name only, **no fake email** (was hardcoded to a real Gmail address).
- **`exception/GlobalExceptionHandler.java`** — adds `AccessDeniedException` (403); generic `Exception` returns generic message.

---

## 10. Tests (rewritten to match new APIs)

All pre-existing unit tests were rewritten to match the new method signatures and security model:

- `hams-auth/...JwtUtilTest.java` — uses `generateAccessToken` / `generateRefreshToken`, asserts `iss`/`jti`/`type` claims.
- `hams-auth/...AuthServiceTest.java` — mocks `LoginThrottlingService` + `TokenBlacklist`; asserts generic-error and lockout behaviour.
- `hams-auth/...AuthControllerTest.java` — adapted to the new `AuthResponse` shape.
- `hams-gateway/...JwtAuthenticationFilterTest.java` — sets `internalGatewaySecret`, validates issuer.
- `doctor-schedule-service/...SlotServiceImplTest.java` — adapted to the lock-aware service.
- `appointment-scheduling-service/...AppointmentServiceImplTest.java` — establishes `SecurityContext` for patient identity, exercises the new saga and the duplicate-slot guard.
- `hams-medical/...MedicalHistoryServiceTest.java` — establishes `SecurityContext` for doctor identity.
- `hams-medical/...AuthClientTest.java` — adapted to the parameterless `getCurrentUser()`.
- `notification-service/...NotificationServiceTest.java` — adapted to the batched `markAllAsRead`, removed list-based assertions.
- `notification-service/...ProfileClientFallbackTest.java` — asserts placeholder + null email.
- `profile-management-service/...PatientProfileServiceTest.java`, `DoctorProfileServiceTest.java` — set `SecurityContext` to ADMIN to exercise service logic.

---

## 11. Issue → fix matrix (from the original audit)

| # | Original finding | Status |
|---|---|---|
| Slot booking/cancel unauthenticated (`@PreAuthorize` commented out) | Restored, patientId from JWT, `/book-internal` requires ADMIN | ✅ |
| IDOR on medical history & documents | Ownership checks via `loadAndAssertReadable` | ✅ |
| IDOR on appointments | Patient self/admin enforced; doctor sees only own | ✅ |
| IDOR on patient/doctor profiles | Patient/doctor self-or-admin everywhere | ✅ |
| IDOR on notifications | Patient/doctor self-or-admin on every endpoint | ✅ |
| Profile deactivation IDOR | Same ownership checks | ✅ |
| JWT secret hardcoded & shared | Externalized to `JWT_SECRET`; fail-closed on missing | ✅ |
| Spoofable `X-Internal-Gateway` | Replaced with HMAC-signed envelope | ✅ |
| Race condition double-booking | Pessimistic lock + `@Version` + `existsBySlotIdAndStatus` | ✅ |
| `ddl-auto=create` in production | Default `validate`; controlled by `JPA_DDL_AUTO` | ✅ |
| Hardcoded DB credentials | All externalized to env vars | ✅ |
| No transactional consistency across services | Hold-then-book saga with rollback via `safeReleaseSlot` | ✅ |
| `@CrossOrigin("*")` on profile controllers | Removed; CORS centralized at gateway | ✅ |
| `ex.getMessage()` leak in exception handlers | All global handlers return generic messages | ✅ |
| Circuit breaker disabled on appointment service | Enabled; Resilience4j config added | ✅ |
| No Feign timeouts | 3 s connect / 5 s read on every service | ✅ |
| Missing fallbacks | `SlotClientFallback`, `NotificationClientFallback`, hardened `ProfileClientFallback` | ✅ |
| File download path traversal + IDOR | Filename sanitized to UUID; ownership checked via parent history; `attachment` + nosniff | ✅ |
| File upload validation weak | Magic-byte sniffing + safe extension + path containment | ✅ |
| No rate limiting on auth | `LoginThrottlingService` (5 attempts / 15 min lockout) | ✅ |
| No pagination on lists | `Pageable` on appointments, notifications, profiles | ✅ |
| BCrypt default strength | Strength 12 | ✅ |
| PII in logs | Email no longer logged at INFO; audit log uses ids | ✅ |
| No token revocation / refresh | `TokenBlacklist` + refresh-token grant + logout endpoint | ✅ |
| No security audit logging | `AUDIT`-prefixed logs on every sensitive event | ✅ |
| Actuator exposes env/loggers | Reduced to `health,info`; non-public requires ADMIN | ✅ |
| HikariCP defaults | Pool sizing + leak detection on every service | ✅ |
| N+1 in markAllAsRead | Single `UPDATE` JPQL query | ✅ |
| Missing JPA indexes | Added on hot columns (slot, appointment, history) | ✅ |
| No security headers | HSTS / X-Frame-Options / Referrer-Policy in shared SecurityConfig | ✅ |
| Eureka self-preservation off in prod | Defaults to `true`, configurable | ✅ |
| Self-registration as ADMIN | Restricted to PATIENT/DOCTOR | ✅ |
| Account enumeration via login error | Generic error + dummy hash for non-existent users | ✅ |

---

## 12. Items deliberately not done (out of scope for this PR)

These are architectural additions, not bug fixes — they need their own design conversation:

- Docker / docker-compose / Kubernetes manifests
- CI/CD pipeline (GitHub Actions / Jenkins)
- Distributed tracing (Micrometer Tracing + Zipkin/Tempo)
- Centralized logging (ELK / Loki)
- Flyway / Liquibase schema management (the project still relies on Hibernate DDL; recommended next step is `JPA_DDL_AUTO=validate` + Flyway baseline)
- Redis-backed token blacklist + login throttle (in-memory works for single instance; trivial swap)
- HTTPS / mTLS between services (deploy behind a TLS-terminating proxy and add `server.ssl.*` config)
- WAF / rate limit at the gateway (Bucket4j filter would slot in)
- Outbox pattern for notifications (the fallback currently logs and drops)

---

## How to run

1. Copy `.env.example` to `.env` and fill in real values.
2. Generate strong secrets:
   ```
   openssl rand -base64 32   # JWT_SECRET
   openssl rand -base64 32   # INTERNAL_GATEWAY_SECRET
   ```
3. Start MySQL and create databases (`hams`, `hams_appointment_db`, `hams_doctor_schedule`, `hams_notification`, `hams_profile`).
4. The first time the schema is created, set `JPA_DDL_AUTO=update`; thereafter use `validate`.
5. Boot order unchanged: discovery → auth → medical → doctor-schedule → profile → appointment → notification → gateway.
