CREATE TABLE IF NOT EXISTS work_order_attachment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_order_id BIGINT NULL,
  uploader_id BIGINT NOT NULL DEFAULT 0,
  file_name VARCHAR(256) NOT NULL,
  content_type VARCHAR(128) NOT NULL,
  file_size BIGINT NOT NULL,
  file_data LONGBLOB NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_work_order_attachment_work_order_id (work_order_id),
  INDEX idx_work_order_attachment_uploader_id (uploader_id)
);
