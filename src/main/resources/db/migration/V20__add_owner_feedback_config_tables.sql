CREATE TABLE owner_feedback_type_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type_code VARCHAR(16) NOT NULL,
    sub_type_code VARCHAR(32) NOT NULL,
    sub_type_name VARCHAR(64) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    sort_no INT NOT NULL DEFAULT 100,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_feedback_type_sub_type (type_code, sub_type_code)
);

CREATE TABLE owner_feedback_process_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type_code VARCHAR(16) NOT NULL UNIQUE,
    limit_hours INT NOT NULL DEFAULT 24,
    urge_max_count INT NOT NULL DEFAULT 10,
    overtime_auto_remind TINYINT(1) NOT NULL DEFAULT 1,
    overtime_auto_escalate TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE TABLE owner_feedback_reply_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_name VARCHAR(64) NOT NULL,
    template_text VARCHAR(255) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    sort_no INT NOT NULL DEFAULT 100,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

INSERT INTO owner_feedback_type_config(type_code, sub_type_code, sub_type_name, enabled, sort_no, created_at, updated_at) VALUES
('COMPLAINT','NOISE','噪音扰民',1,10,NOW(3),NOW(3)),
('COMPLAINT','PROPERTY_SERVICE','物业服务',1,20,NOW(3),NOW(3)),
('COMPLAINT','HYGIENE','环境卫生',1,30,NOW(3),NOW(3)),
('REPORT','ILLEGAL_PARKING','违规停车',1,40,NOW(3),NOW(3)),
('REPORT','SAFETY','安全隐患',1,50,NOW(3),NOW(3)),
('SUGGESTION','FACILITY_DAMAGE','设施损坏',1,60,NOW(3),NOW(3)),
('PRAISE','OTHER','其他',1,70,NOW(3),NOW(3));

INSERT INTO owner_feedback_process_config(type_code, limit_hours, urge_max_count, overtime_auto_remind, overtime_auto_escalate, created_at, updated_at) VALUES
('COMPLAINT',24,10,1,1,NOW(3),NOW(3)),
('SUGGESTION',72,10,1,0,NOW(3),NOW(3)),
('REPORT',24,20,1,1,NOW(3),NOW(3)),
('PRAISE',168,3,0,0,NOW(3),NOW(3));

INSERT INTO owner_feedback_reply_template(template_name, template_text, enabled, sort_no, created_at, updated_at) VALUES
('受理通知','您好，您的问题我们已受理，正在安排处理。',1,10,NOW(3),NOW(3)),
('处理中反馈','您好，您的问题正在处理中，感谢您的耐心等待。',1,20,NOW(3),NOW(3)),
('结案回复','您好，您的问题已处理完成，欢迎对服务进行评价。',1,30,NOW(3),NOW(3));
