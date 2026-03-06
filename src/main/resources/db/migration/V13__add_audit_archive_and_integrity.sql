ALTER TABLE audit_event
  ADD COLUMN integrity_hash VARCHAR(128) NULL;

CREATE INDEX idx_audit_integrity_hash ON audit_event (integrity_hash);

CREATE TABLE IF NOT EXISTS audit_event_archive (
  id BIGINT PRIMARY KEY,
  trace_id VARCHAR(64) NOT NULL,
  module VARCHAR(32) NOT NULL,
  event_type VARCHAR(64) NOT NULL,
  action VARCHAR(32) NOT NULL,
  actor_id BIGINT NULL,
  actor_name VARCHAR(64) NULL,
  actor_role VARCHAR(32) NULL,
  target_type VARCHAR(32) NULL,
  target_id BIGINT NULL,
  target_name VARCHAR(128) NULL,
  result VARCHAR(16) NOT NULL,
  risk_level VARCHAR(16) NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(512) NULL,
  request_path VARCHAR(256) NULL,
  request_method VARCHAR(16) NULL,
  error_code VARCHAR(64) NULL,
  error_message VARCHAR(512) NULL,
  before_json JSON NULL,
  after_json JSON NULL,
  extra_json JSON NULL,
  integrity_hash VARCHAR(128) NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_archive_created_at (created_at),
  INDEX idx_archive_module_event_time (module, event_type, created_at)
);
