# WorkPulse – Security

What was hardened, where it lives, and how to verify it. Base URL below: `http://localhost:8000`.

## 1. Authentication & authorization
| Measure | Where | How to verify |
|---|---|---|
| Self sign-up is **request-only with admin approval**: `POST /api/auth/signup` stores a pending request (BCrypt-hashed password) and creates **no account and no token**. An admin approves it in *Sign-up requests*; only then is a user created. Approved users are always `EMPLOYEE` – the role picked at sign-up (IT Admin, HR, …) is just a job-title label and cannot grant permissions. The response is identical whether or not the email is already registered (no enumeration), requests are capped at 5 / IP / hour and 500 pending in total. | `SignupService`, `AdminSignupController`, `V4__signup_requests.sql` | Sign up, then try to sign in → "awaiting admin approval". `POST /api/auth/signup` with `"jobRole":"SUPER_ADMIN"` → 400. As an employee, `GET /api/admin/signup-requests` → 403 |
| Only `POST /api/auth/login`, `POST /api/auth/signup` and `/actuator/health` are public; every other path is authenticated, unknown paths are `denyAll`. | `SecurityConfig` | `curl -i localhost:8000/api/admin/dashboard` → 401 |
| `/api/admin/**` requires ROLE_ADMIN at URL level **and** `@PreAuthorize("hasRole('ADMIN')")` on each controller. | `SecurityConfig`, controllers | Log in as an employee, call any `/api/admin/...` endpoint → **403** |
| Identity comes only from the JWT. Employee endpoints never accept a user id; role and active flag are re-read from the DB on every request (the token's role claim is not trusted). | `JwtAuthFilter`, `EmployeeController` | See IDOR test below |
| IDOR: employee log lookups use `findByIdAndUserId(id, <jwt user>)`, so another user's log id returns **404**, never its data. Admin endpoints are admin-only. | `DailyLogService.getOwn/editOwn` | As employee A: `GET /api/employee/logs/<id of B's log>` → 404; `PUT` the same → 404 |
| Role escalation impossible: no employee-facing DTO has a role field; only an admin can set a role (`EmployeeRequest`), and nobody can change their own role. | `Dtos`, `EmployeeService` | Send `{"role":"ADMIN"}` in any employee request → ignored; `PUT /api/admin/employees/<own id>` with another role → 400 |
| Frontend: `ProtectedRoute` redirects unauthenticated users to /login, wrong-role users to their own home, and users with a pending password change to /profile. Admin pages never render for employees. | `ProtectedRoute.jsx`, `App.jsx` | As employee, open `/admin/employees` → redirected to `/dashboard` |
| Forced password change after an admin creates/resets an account. Until changed, every endpoint except profile / change-password / logout returns 403 `PASSWORD_CHANGE_REQUIRED`. | `JwtAuthFilter`, `User.mustChangePassword` | Create an employee, log in as them, call `/api/employee/logs` → 403 |

## 2. JWT
- Secret **only** from `JWT_SECRET` (env / git-ignored `.env`). Startup fails if it is shorter than 32 chars, a placeholder (`change-me`, `<...>`, low entropy) or missing (outside `dev`, where a random one-time secret is generated).
- HS256 only; unsigned (`alg: none`), tampered, wrong-key, wrong-issuer and expired tokens are rejected (`JwtServiceTest`).
- Expiry 8 h default (`JWT_EXPIRY_MINUTES`), hard maximum 12 h – larger values fail startup.
- Payload: `sub` (user id), `role`, `iss`, `jti`, `iat`, `exp`. No email, name or password data.
- **Server-side logout / revocation:** `POST /api/auth/logout`, password change/reset and deactivation set `users.tokens_valid_after`; older tokens are rejected immediately. The client also drops its copy and auto-signs-out on expiry.
- Client storage: `sessionStorage` (cleared when the tab closes; legacy localStorage copy is removed). Residual risk: XSS could read it – mitigated by React output escaping, no raw-HTML rendering, and the production CSP.
- Verify revocation: log in, copy the token, `POST /api/auth/logout`, reuse the token → 401.

## 3. Rate limiting & brute force (in-memory, per instance; swap `RateLimiter` for Redis if you scale out)
| Endpoint | Limit |
|---|---|
| `POST /api/auth/login` | 5 failed attempts / email / 15 min (`LoginRateLimiter`) **and** 20 requests / IP / 15 min |
| `POST /api/auth/signup` | 5 / IP / hour |
| `PUT /api/employee/password` | 5 / user / 15 min |
| `PUT /api/admin/employees/{id}/reset-password` | 10 / admin / 15 min |
| `GET /api/admin/reports/export` | 10 / user / min |
| all `/api/**` | 300 / user (or IP) / min |

Responses: **429** with `Retry-After`. Login errors are identical for unknown email and wrong password, and BCrypt is run in both cases (no enumeration by message or timing).
Verify: `for i in $(seq 1 6); do curl -s -o /dev/null -w '%{http_code}\n' -X POST localhost:8000/api/auth/login -H 'Content-Type: application/json' -d '{"email":"a@b.com","password":"wrong"}'; done` → 401 ×5, then 429.
Behind a reverse proxy set `TRUST_PROXY=true` (and `FORWARD_HEADERS_STRATEGY=native`) so the real client IP is used.

## 4. Input validation, injection, XSS
- Bean Validation on every request DTO plus service-layer checks (sizes, ranges, max 50 tasks/log, no `<` `>` in names/titles, password policy 8–72 chars with upper + lower + digit, password max 72 for BCrypt).
- Database access only through JPA / Criteria / parameterized JPQL – no string-built SQL. DB `CHECK` constraints back up the enums.
- `Sanitizer` strips control, zero-width and bidi-override characters from all free text.
- React escapes all output; there is **no** `dangerouslySetInnerHTML`/`innerHTML` anywhere (`grep -rn dangerouslySetInnerHTML frontend/src` → none).
- Excel export neutralises formula injection (`=`, `+`, `-`, `@` prefixed with `'`).
- Production frontend build ships a strict Content-Security-Policy meta tag (`vite.config.js`); set the same as an HTTP header on your web server.

## 5. Secrets & configuration
- No secrets in source: no default DB password, no default JWT secret, no seeded credentials. First admin comes from `SEED_ADMIN_EMAIL` / `SEED_ADMIN_PASSWORD` (must change password at first login). Demo data requires `SEED_DEMO_DATA=true` + `SEED_DEMO_PASSWORD` and never runs under `prod`.
- `.env` files are git-ignored (`.gitignore`); only `.env.example` files with placeholders are committed. `docker-compose.yml` refuses to start without `DB_PASSWORD` and `JWT_SECRET`; Postgres is bound to 127.0.0.1.
- The frontend only knows `VITE_API_BASE_URL` – no keys or credentials.
- CORS: explicit origins from `CORS_ALLOWED_ORIGINS`; wildcards fail startup; credentials disabled.
- **If you ever committed real secrets earlier, rotate them.**

## 6. Business logic
- One log per user per day: service check **and** `UNIQUE (user_id, log_date)` (race → 409). Verify: submit twice → second is 409.
- Employees edit only today's log before the deadline; afterwards 403 (read-only). Admin edits any time, audited (`LOG_EDITED by=admin`).
- Soft delete only: users (`active=false`) and logs (`active=false`); nothing is hard-deleted.

## 7. Error handling, headers, audit
- Consistent `{status, message, errors[]}` for 400/401/403/404/405/415/429/500; 500s never expose stack traces or internals (`server.error.*: never`, `GlobalExceptionHandler`).
- Headers: `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Permissions-Policy`, `Cross-Origin-Resource-Policy`, HSTS (HTTPS only). Check with `curl -i localhost:8000/actuator/health`.
- Audit trail (Admin → Audit): LOGIN, LOGIN_FAILED, LOGIN_BLOCKED, LOGOUT, EMPLOYEE_CREATED/UPDATED/ACTIVATED/DEACTIVATED (role changes recorded), PASSWORD_CHANGED, PASSWORD_CHANGE_FAILED, PASSWORD_RESET, SIGNUP_REQUESTED, SIGNUP_APPROVED, SIGNUP_REJECTED, LOG_SUBMITTED/EDITED/DELETED/APPROVED/REJECTED, SETTINGS_UPDATED, REPORT_EXPORTED. Secrets are never written to audit details.

## 8. Automated tests (`mvn test`)
`SignupServiceTest` (request creates no user, approval creates EMPLOYEE only, duplicate / flood handling), `JwtServiceTest` (none-alg, tamper, expiry, issuer, weak secret), `JwtAuthFilterTest` (revocation, inactive user, forced password change, role from DB), `RateLimitFilterTest`, `RateLimiterTest`, `AuthServiceTest`, `SanitizerTest`, `SecurityHelpersTest` (formula injection), plus the existing log / employee / report tests.

## 9. Known limitations / intentionally skipped
- Rate limiter and the reminder job are in-memory (single instance).
- JWT is in `sessionStorage`, not an httpOnly cookie (would need CSRF handling); no refresh tokens (8 h sessions).
- No MFA / account lockout beyond rate limits; no password-breach check.
- Security response headers for the **frontend** must be set by whatever serves `dist/` (the CSP meta tag covers the essentials).
- Approval is by any administrator (there are no per-department admins yet).
- The backend was syntax-checked but could not be fully compiled or run in the environment where these changes were written (no Maven repository access) – run `mvn clean package` and the checks above on your machine.
- `backend/.env` in the download is a local-development file with throw-away values; it is git-ignored. Create fresh secrets for any shared or production environment.
