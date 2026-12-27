-- Security hardening
-- Forced password change after an admin creates / resets an account
ALTER TABLE users ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
-- Server-side token revocation: JWTs issued before this instant are rejected (logout, password change/reset, deactivation)
ALTER TABLE users ADD COLUMN tokens_valid_after TIMESTAMPTZ;
-- Defense in depth: the database itself rejects invalid enum values
ALTER TABLE daily_logs ADD CONSTRAINT chk_daily_logs_status CHECK (status IN ('ON_TIME','LATE'));
ALTER TABLE daily_logs ADD CONSTRAINT chk_daily_logs_review_status CHECK (review_status IN ('PENDING','APPROVED','REJECTED'));
-- Notification / failed-login lookups
CREATE INDEX idx_audit_action_ts ON audit_logs (action, "timestamp");
