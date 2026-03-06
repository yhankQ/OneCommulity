CREATE TABLE IF NOT EXISTS audit_risk_alert (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  rule_code VARCHAR(64) NOT NULL,
  risk_level VARCHAR(16) NOT NULL,
  audit_event_id BIGINT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
  handler_id BIGINT NULL,
  resolved_at DATETIME(3) NULL,
  note VARCHAR(512) NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_alert_status_created_at (status, created_at),
  INDEX idx_alert_rule_created_at (rule_code, created_at),
  INDEX idx_alert_event_id (audit_event_id)
);
