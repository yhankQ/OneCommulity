CREATE TABLE IF NOT EXISTS oc_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  uid VARCHAR(64) NOT NULL UNIQUE,
  role VARCHAR(32) NOT NULL,
  name VARCHAR(64) NOT NULL,
  mobile VARCHAR(32) NOT NULL,
  status VARCHAR(32) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(128) NOT NULL,
  content_rich TEXT NOT NULL,
  level VARCHAR(16) NOT NULL,
  notice_type VARCHAR(16) NOT NULL,
  status VARCHAR(16) NOT NULL,
  is_pinned TINYINT(1) NOT NULL,
  effective_start_at DATETIME(3) NOT NULL,
  effective_end_at DATETIME(3) NOT NULL,
  publisher_id BIGINT NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS notice_target (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  notice_id BIGINT NOT NULL,
  target_type VARCHAR(16) NOT NULL,
  target_value VARCHAR(64) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS notice_receipt (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  notice_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  receipt_type VARCHAR(8) NOT NULL,
  ack_at DATETIME(3),
  client_ip VARCHAR(64),
  user_agent VARCHAR(256),
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_notice_receipt (notice_id, user_id, receipt_type)
);

CREATE TABLE IF NOT EXISTS work_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(64) NOT NULL UNIQUE,
  owner_id BIGINT NOT NULL,
  house_id BIGINT,
  category VARCHAR(16) NOT NULL,
  content_text TEXT NOT NULL,
  location_text VARCHAR(128),
  status VARCHAR(16) NOT NULL,
  accepted_by BIGINT,
  assigned_by BIGINT,
  completed_at DATETIME(3),
  closed_at DATETIME(3),
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS work_order_assignment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  action_type VARCHAR(16) NOT NULL,
  from_user_id BIGINT,
  to_user_id BIGINT NOT NULL,
  action_at DATETIME(3) NOT NULL,
  remark VARCHAR(256),
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS work_order_process_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  action_type VARCHAR(16) NOT NULL,
  content_text TEXT NOT NULL,
  media_urls TEXT,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS work_order_evaluation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL UNIQUE,
  owner_id BIGINT NOT NULL,
  star INT NOT NULL,
  comment_text TEXT,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS work_order_appeal (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  owner_id BIGINT NOT NULL,
  reason TEXT NOT NULL,
  status VARCHAR(16) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS im_session (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL UNIQUE,
  status VARCHAR(16) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS im_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  sender_id BIGINT NOT NULL,
  msg_type VARCHAR(16) NOT NULL,
  content TEXT NOT NULL,
  filtered_content TEXT,
  is_blocked TINYINT(1) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS sensitive_word (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  word VARCHAR(64) NOT NULL UNIQUE,
  level VARCHAR(16) NOT NULL,
  enabled TINYINT(1) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS filter_hit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  message_id BIGINT NOT NULL,
  hit_word VARCHAR(64) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS evidence_export (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  export_scope VARCHAR(32) NOT NULL,
  file_url VARCHAR(256) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS supervision_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  source_work_order_id BIGINT NOT NULL,
  trigger_type VARCHAR(32) NOT NULL,
  assignee_id BIGINT,
  due_at DATETIME(3) NOT NULL,
  result_text TEXT,
  status VARCHAR(32) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS alert_event (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NOT NULL,
  alert_type VARCHAR(32) NOT NULL,
  threshold_minutes INT NOT NULL,
  triggered_at DATETIME(3) NOT NULL,
  status VARCHAR(32) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);
