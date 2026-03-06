CREATE TABLE IF NOT EXISTS notice_operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  notice_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  action_type VARCHAR(32) NOT NULL,
  detail_text VARCHAR(512),
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_notice_operation_log_notice_id (notice_id),
  INDEX idx_notice_operation_log_operator_id (operator_id)
);
