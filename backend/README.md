# WorkPulse Backend (Phase 1)
Java 17 · Spring Boot 3.2 · PostgreSQL 16 · Flyway · JWT

## Run
    docker compose up --build        # API on http://localhost:8000, health: /actuator/health
Local (needs Postgres): copy `.env.example` to `.env`, fill it in, then `mvn spring-boot:run` (all secrets come from env / `.env`; see SECURITY.md)

Profiles: `dev` (default; random one-time JWT secret if `JWT_SECRET` unset) and `prod` (REQUIRES `JWT_SECRET` 32+ chars and `CORS_ALLOWED_ORIGINS`, never seeds demo data).
First admin: `SEED_ADMIN_EMAIL` / `SEED_ADMIN_PASSWORD`; optional demo data: `SEED_DEMO_DATA=true` + `SEED_DEMO_PASSWORD`.

## Notes
- Pagination: `page` is 1-based, `size` max 100; responses `{items,total,page,size,totalPages}`.
- Soft delete: users via `active=false`; logs via `status=DELETED` (a re-submit on that date revives the same row because of UNIQUE(user_id, log_date)).
- Edit deadline: `system_settings.LOG_EDIT_DEADLINE` (HH:mm, default 23:59) in `APP_TIMEZONE` (default Asia/Kolkata).

## SRS alignment (v1.0)
- Deadline default 19:00 (`system_settings.daily_deadline_time`), `allow_late_submission` — editable via `GET/PUT /api/admin/settings`.
- Log status `ON_TIME` / `LATE` (set at submit); `MISSING` is derived. Soft delete via `daily_logs.active`.
- Employee edit allowed only same day before deadline; admin can edit anytime (audited). Login rate limit: 5 fails / 15 min per email.
- `DELETE /api/admin/employees/{id}` = soft deactivate (also `PUT .../deactivate`).
- Pending (Phase 2): reports/export, approve/reject, email reminders, audit-trail UI, weekend deadline rules, force-password-change on first login.

## Phase 2 (added)
- Approve / reject logs: `PUT /api/admin/logs/{id}/approve|reject` (employee edit of a rejected log resets it to PENDING).
- Reports: `GET /api/admin/reports/summary` and `/export?format=xlsx|pdf` (params: from, to, employeeId, departmentId). Missing = Mon-Fri days without a log.
- Audit trail: `GET /api/admin/audit` (userId, action, from, to, page, size).
- Reminders + admin digest: scheduled every minute on Mon-Fri; settings via `GET/PUT /api/admin/settings`.
  Email is sent only when SPRING_MAIL_HOST (+ PORT/USERNAME/PASSWORD, SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true, SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true, MAIL_FROM) are set; otherwise it only logs.
- Tests: `mvn test` (JUnit 5 + Mockito: one-log-per-day, deadline/late, identity-from-token, soft delete, reports, rate limiter).

## Security + Phase 3 additions
- See `../SECURITY.md`. New endpoints (admin): `GET /api/admin/analytics?days=`, `GET /api/admin/employees/{id}/performance`, `GET /api/admin/notifications`; `POST /api/auth/logout`. `/api/auth/register` is removed; `POST /api/auth/signup` files a request (admin approval via `GET/PUT /api/admin/signup-requests[/{id}/approve|reject]`). `PUT /api/employee/password` now returns `{token,user}`.
