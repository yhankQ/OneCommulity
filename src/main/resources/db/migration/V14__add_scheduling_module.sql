CREATE TABLE IF NOT EXISTS oc_shift_definition (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  shift_code VARCHAR(32) NOT NULL UNIQUE,
  shift_name VARCHAR(64) NOT NULL,
  start_time TIME NULL,
  end_time TIME NULL,
  is_rest_day TINYINT(1) NOT NULL DEFAULT 0,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  sort_no INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_shift_enabled_sort (enabled, sort_no)
);

CREATE TABLE IF NOT EXISTS oc_shift_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  template_name VARCHAR(64) NOT NULL,
  description_text VARCHAR(256) NULL,
  content_json JSON NOT NULL,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS oc_schedule_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  max_weekly_minutes INT NOT NULL DEFAULT 2400,
  max_consecutive_work_days INT NOT NULL DEFAULT 6,
  min_shift_interval_minutes INT NOT NULL DEFAULT 480,
  allow_holiday_auto_skip TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS oc_holiday_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  holiday_date DATE NOT NULL UNIQUE,
  holiday_name VARCHAR(64) NOT NULL,
  holiday_type VARCHAR(32) NOT NULL DEFAULT 'STATUTORY',
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_holiday_date_enabled (holiday_date, enabled)
);

CREATE TABLE IF NOT EXISTS oc_staff_schedule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  staff_id BIGINT NOT NULL,
  schedule_date DATE NOT NULL,
  shift_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
  locked TINYINT(1) NOT NULL DEFAULT 0,
  lock_reason VARCHAR(128) NULL,
  overtime_minutes INT NOT NULL DEFAULT 0,
  note_text VARCHAR(256) NULL,
  assigned_by BIGINT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_staff_date (staff_id, schedule_date),
  INDEX idx_schedule_date_status (schedule_date, status),
  INDEX idx_schedule_staff_date (staff_id, schedule_date),
  INDEX idx_schedule_locked (locked)
);

CREATE TABLE IF NOT EXISTS oc_shift_swap_request (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  from_staff_id BIGINT NOT NULL,
  to_staff_id BIGINT NOT NULL,
  from_schedule_id BIGINT NOT NULL,
  to_schedule_id BIGINT NOT NULL,
  reason_text VARCHAR(256) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  reviewer_id BIGINT NULL,
  reviewed_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_swap_status_created_at (status, created_at)
);

CREATE TABLE IF NOT EXISTS oc_attendance_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  staff_id BIGINT NOT NULL,
  schedule_id BIGINT NULL,
  attendance_date DATE NOT NULL,
  check_in_at DATETIME(3) NULL,
  check_out_at DATETIME(3) NULL,
  check_in_location VARCHAR(128) NULL,
  check_out_location VARCHAR(128) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
  abnormal_reason VARCHAR(128) NULL,
  work_minutes INT NOT NULL DEFAULT 0,
  overtime_minutes INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_attendance_staff_date (staff_id, attendance_date),
  INDEX idx_attendance_date_status (attendance_date, status),
  INDEX idx_attendance_staff_date (staff_id, attendance_date)
);

CREATE TABLE IF NOT EXISTS oc_leave_request (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  staff_id BIGINT NOT NULL,
  leave_type VARCHAR(16) NOT NULL,
  start_at DATETIME(3) NOT NULL,
  end_at DATETIME(3) NOT NULL,
  reason_text VARCHAR(256) NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  reviewer_id BIGINT NULL,
  reviewed_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_leave_staff_created_at (staff_id, created_at),
  INDEX idx_leave_status_created_at (status, created_at)
);
