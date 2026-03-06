CREATE TABLE IF NOT EXISTS oc_message_reminder (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    remind_type VARCHAR(32) NOT NULL,
    title VARCHAR(128) NOT NULL,
    content_text VARCHAR(512) NOT NULL,
    ref_type VARCHAR(32) NULL,
    ref_id BIGINT NULL,
    read_flag TINYINT(1) NOT NULL DEFAULT 0,
    read_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_reminder_user_read_created ON oc_message_reminder(user_id, read_flag, created_at);
CREATE INDEX idx_reminder_type_created ON oc_message_reminder(remind_type, created_at);
