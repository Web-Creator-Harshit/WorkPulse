CREATE TABLE departments (
  id BIGSERIAL PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE, description VARCHAR(500), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY, name VARCHAR(100) NOT NULL, email VARCHAR(150) NOT NULL UNIQUE, password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','EMPLOYEE')), department_id BIGINT REFERENCES departments(id) ON DELETE SET NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
CREATE TABLE daily_logs (
  id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT, log_date DATE NOT NULL,
  work_summary TEXT NOT NULL, total_hours NUMERIC(4,1) NOT NULL CHECK (total_hours > 0 AND total_hours <= 16),
  challenges TEXT, next_day_plan TEXT, remarks TEXT,
  status VARCHAR(20) NOT NULL DEFAULT 'ON_TIME',          -- ON_TIME | LATE (MISSING is derived, never stored)
  active BOOLEAN NOT NULL DEFAULT TRUE,                    -- soft delete flag (admin delete)
  submitted_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  -- BUSINESS RULE #1: one log per employee per date, enforced at DB level
  CONSTRAINT uq_daily_logs_user_date UNIQUE (user_id, log_date));
CREATE INDEX idx_daily_logs_date ON daily_logs (log_date);
CREATE TABLE tasks (
  id BIGSERIAL PRIMARY KEY, daily_log_id BIGINT NOT NULL REFERENCES daily_logs(id) ON DELETE CASCADE,
  title VARCHAR(200) NOT NULL, description TEXT, status VARCHAR(30) NOT NULL, hours NUMERIC(4,1) NOT NULL DEFAULT 0);
CREATE INDEX idx_tasks_log ON tasks (daily_log_id);
CREATE TABLE audit_logs (
  id BIGSERIAL PRIMARY KEY, user_id BIGINT, action VARCHAR(50) NOT NULL, entity VARCHAR(50), entity_id BIGINT,
  "timestamp" TIMESTAMPTZ NOT NULL DEFAULT now(), details TEXT);
CREATE INDEX idx_audit_user ON audit_logs (user_id);
CREATE TABLE system_settings (
  setting_key VARCHAR(100) PRIMARY KEY, setting_value VARCHAR(500) NOT NULL, description VARCHAR(255), updated_at TIMESTAMPTZ NOT NULL DEFAULT now());
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
 ('daily_deadline_time', '19:00', 'Daily log deadline (HH:mm, local time). Default 7:00 PM per SRS'),
 ('allow_late_submission', 'true', 'If false, submissions after the deadline are blocked');
