CREATE TABLE IF NOT EXISTS oc_staff_operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  staff_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  operator_name VARCHAR(64),
  operation_type VARCHAR(32) NOT NULL,
  operation_detail VARCHAR(512),
  ip_address VARCHAR(64),
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_staff_operation_log_staff_id (staff_id),
  INDEX idx_staff_operation_log_operator_id (operator_id)
);
