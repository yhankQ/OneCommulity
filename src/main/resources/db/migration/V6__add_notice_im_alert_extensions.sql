CREATE TABLE IF NOT EXISTS notice_attachment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  notice_id BIGINT NOT NULL,
  media_type VARCHAR(16) NOT NULL,
  file_name VARCHAR(256) NOT NULL,
  file_url VARCHAR(512) NOT NULL,
  file_size BIGINT NOT NULL DEFAULT 0,
  sort_no INT NOT NULL DEFAULT 0,
  uploaded_by BIGINT NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_notice_attachment_notice_id (notice_id),
  INDEX idx_notice_attachment_media_type (media_type)
);

CREATE TABLE IF NOT EXISTS im_message_read (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  message_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  read_at DATETIME(3) NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_im_message_read (message_id, user_id),
  INDEX idx_im_message_read_session_user (session_id, user_id)
);

CREATE TABLE IF NOT EXISTS alert_notification_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alert_event_id BIGINT NOT NULL,
  channel VARCHAR(16) NOT NULL,
  receiver_id BIGINT NULL,
  receiver_mobile VARCHAR(32) NULL,
  provider VARCHAR(32) NULL,
  provider_request_id VARCHAR(128) NULL,
  send_status VARCHAR(16) NOT NULL,
  error_message VARCHAR(512) NULL,
  sent_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_alert_notify_event_id (alert_event_id),
  INDEX idx_alert_notify_channel_status (channel, send_status)
);

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE evidence_export ADD COLUMN export_status VARCHAR(16) NOT NULL DEFAULT ''SUCCESS''',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'evidence_export'
    AND COLUMN_NAME = 'export_status'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE evidence_export ADD COLUMN error_message VARCHAR(512) NULL',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'evidence_export'
    AND COLUMN_NAME = 'error_message'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE evidence_export ADD COLUMN file_size BIGINT NULL',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'evidence_export'
    AND COLUMN_NAME = 'file_size'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE evidence_export ADD COLUMN finished_at DATETIME(3) NULL',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'evidence_export'
    AND COLUMN_NAME = 'finished_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'CREATE INDEX idx_evidence_export_status ON evidence_export (export_status)',
    'SELECT 1'
  )
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'evidence_export'
    AND INDEX_NAME = 'idx_evidence_export_status'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
