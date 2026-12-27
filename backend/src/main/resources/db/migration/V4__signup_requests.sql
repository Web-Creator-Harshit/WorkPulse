-- Self sign-up with admin approval: a public sign-up only creates a REQUEST; the user account is created when an admin approves it.
ALTER TABLE users ADD COLUMN job_role VARCHAR(40);   -- job title chosen at sign-up (IT Admin, HR, ...). Not a permission: every approved account is an EMPLOYEE.
CREATE TABLE registration_requests (
  id BIGSERIAL PRIMARY KEY, name VARCHAR(100) NOT NULL, email VARCHAR(150) NOT NULL, password VARCHAR(255) NOT NULL,   -- BCrypt hash only
  job_role VARCHAR(40) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','APPROVED','REJECTED')),
  review_reason VARCHAR(500), reviewed_by BIGINT REFERENCES users(id) ON DELETE SET NULL, reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE UNIQUE INDEX uq_registration_pending_email ON registration_requests (lower(email)) WHERE status = 'PENDING';
CREATE INDEX idx_registration_status ON registration_requests (status, created_at);
