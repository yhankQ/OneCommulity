ALTER TABLE work_order
    ADD COLUMN completed_by BIGINT NULL AFTER closed_at;

ALTER TABLE work_order
    ADD INDEX idx_wo_completed_by_completed_at (completed_by, completed_at);

ALTER TABLE work_order_evaluation
    ADD COLUMN staff_id BIGINT NULL AFTER owner_id,
    ADD COLUMN is_edited TINYINT(1) NOT NULL DEFAULT 0 AFTER comment_text,
    ADD COLUMN edited_at DATETIME(3) NULL AFTER is_edited,
    ADD COLUMN edit_count INT NOT NULL DEFAULT 0 AFTER edited_at;

ALTER TABLE work_order_evaluation
    ADD INDEX idx_eval_staff_created_at (staff_id, created_at),
    ADD INDEX idx_eval_star_created_at (star, created_at);

CREATE TABLE IF NOT EXISTS work_order_eval_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tag_code VARCHAR(64) NOT NULL UNIQUE,
    tag_name VARCHAR(64) NOT NULL,
    sentiment VARCHAR(16) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    sort_no INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    INDEX idx_tag_enabled_sort (enabled, sort_no)
);

CREATE TABLE IF NOT EXISTS work_order_eval_tag_rel (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    evaluation_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_eval_tag_rel (evaluation_id, tag_id),
    INDEX idx_eval_tag_rel_evaluation_id (evaluation_id),
    INDEX idx_eval_tag_rel_tag_id (tag_id)
);

CREATE TABLE IF NOT EXISTS staff_rating_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    staff_id BIGINT NOT NULL,
    stat_date DATE NOT NULL,
    evaluation_count INT NOT NULL DEFAULT 0,
    positive_count INT NOT NULL DEFAULT 0,
    average_star DECIMAL(5,2) NOT NULL DEFAULT 0,
    weighted_score DECIMAL(8,4) NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_staff_rating_daily (staff_id, stat_date)
);

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'FAST_RESPONSE', '响应快', 'POSITIVE', 1, 10, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'FAST_RESPONSE');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'GOOD_ATTITUDE', '态度好', 'POSITIVE', 1, 20, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'GOOD_ATTITUDE');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'PROFESSIONAL', '处理专业', 'POSITIVE', 1, 30, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'PROFESSIONAL');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'ON_TIME', '按时上门', 'POSITIVE', 1, 40, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'ON_TIME');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'SLOW_RESPONSE', '响应慢', 'NEGATIVE', 1, 110, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'SLOW_RESPONSE');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'UNRESOLVED', '处理不彻底', 'NEGATIVE', 1, 120, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'UNRESOLVED');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'BAD_COMMUNICATION', '沟通差', 'NEGATIVE', 1, 130, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'BAD_COMMUNICATION');

INSERT INTO work_order_eval_tag (tag_code, tag_name, sentiment, enabled, sort_no, created_at, updated_at)
SELECT 'LATE_ARRIVAL', '迟到', 'NEGATIVE', 1, 140, NOW(3), NOW(3)
WHERE NOT EXISTS (SELECT 1 FROM work_order_eval_tag WHERE tag_code = 'LATE_ARRIVAL');
