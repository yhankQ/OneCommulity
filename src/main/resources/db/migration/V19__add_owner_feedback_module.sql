CREATE TABLE owner_feedback (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    feedback_no VARCHAR(64) NOT NULL UNIQUE,
    owner_id BIGINT NOT NULL,
    type_code VARCHAR(16) NOT NULL,
    sub_type_code VARCHAR(32),
    title VARCHAR(128) NOT NULL,
    content_text TEXT NOT NULL,
    location_text VARCHAR(128),
    anonymous_flag TINYINT(1) NOT NULL DEFAULT 0,
    confidential_flag TINYINT(1) NOT NULL DEFAULT 0,
    media_json JSON,
    expected_time_code VARCHAR(16),
    urgency_code VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    status_code VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    assignee_id BIGINT,
    assignee_name VARCHAR(64),
    urge_count INT NOT NULL DEFAULT 0,
    last_urge_at DATETIME(3),
    reply_text TEXT,
    reply_private_flag TINYINT(1) NOT NULL DEFAULT 0,
    reject_reason VARCHAR(255),
    closed_at DATETIME(3),
    closed_by BIGINT,
    evaluate_star INT,
    evaluate_text VARCHAR(255),
    evaluated_at DATETIME(3),
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE TABLE owner_feedback_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    feedback_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    operator_id BIGINT,
    operator_name VARCHAR(64),
    content_text TEXT,
    attachment_json JSON,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    INDEX idx_feedback_progress_feedback_created (feedback_id, created_at),
    CONSTRAINT fk_feedback_progress_feedback FOREIGN KEY (feedback_id) REFERENCES owner_feedback(id)
);

CREATE INDEX idx_owner_feedback_owner_status_created ON owner_feedback (owner_id, status_code, created_at);
CREATE INDEX idx_owner_feedback_status_type_urgency_created ON owner_feedback (status_code, type_code, urgency_code, created_at);
CREATE INDEX idx_owner_feedback_assignee_status_created ON owner_feedback (assignee_id, status_code, created_at);
