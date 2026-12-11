-- Approve / reject (FR-ADM-003)
ALTER TABLE daily_logs ADD COLUMN review_status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE daily_logs ADD COLUMN review_reason VARCHAR(500);
ALTER TABLE daily_logs ADD COLUMN reviewed_by BIGINT REFERENCES users(id);
ALTER TABLE daily_logs ADD COLUMN reviewed_at TIMESTAMPTZ;
-- Audit trail filters (FR-AUD-002)
CREATE INDEX idx_audit_action ON audit_logs (action);
CREATE INDEX idx_audit_ts ON audit_logs ("timestamp");
-- Reminders / digest (FR-NOT-001/002)
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
 ('reminder_enabled', 'true', 'Send missing-log reminder emails on working days'),
 ('reminder_time', '18:30', 'Reminder time (HH:mm, local)'),
 ('digest_threshold_percent', '20', 'Email admins at deadline if missing % >= this value');
