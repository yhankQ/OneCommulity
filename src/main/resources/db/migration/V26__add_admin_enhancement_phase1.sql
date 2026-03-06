CREATE TABLE IF NOT EXISTS oc_system_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_key VARCHAR(128) NOT NULL,
    config_group VARCHAR(64) NOT NULL,
    value_type VARCHAR(16) NOT NULL DEFAULT 'STRING',
    value_json LONGTEXT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    version_no BIGINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_system_config_key ON oc_system_config(config_key);
CREATE INDEX idx_system_config_group ON oc_system_config(config_group, enabled, updated_at);

CREATE TABLE IF NOT EXISTS oc_admin_security_policy (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(32) NOT NULL,
    whitelist_enabled TINYINT(1) NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_admin_security_policy_role ON oc_admin_security_policy(role_code);

CREATE TABLE IF NOT EXISTS oc_admin_ip_whitelist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(32) NOT NULL,
    ip_pattern VARCHAR(64) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_admin_ip_whitelist_role ON oc_admin_ip_whitelist(role_code, enabled);

CREATE TABLE IF NOT EXISTS oc_admin_login_lock (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mobile VARCHAR(20) NOT NULL,
    role_code VARCHAR(32) NULL,
    fail_count INT NOT NULL DEFAULT 0,
    locked_until DATETIME(3) NULL,
    last_fail_at DATETIME(3) NULL,
    last_fail_ip VARCHAR(64) NULL,
    last_success_at DATETIME(3) NULL,
    last_success_ip VARCHAR(64) NULL,
    last_success_city VARCHAR(64) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_admin_login_lock_mobile_role ON oc_admin_login_lock(mobile, role_code);
CREATE INDEX idx_admin_login_lock_locked_until ON oc_admin_login_lock(locked_until);

CREATE TABLE IF NOT EXISTS oc_perf_api_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_path VARCHAR(256) NOT NULL,
    request_method VARCHAR(16) NOT NULL,
    status_code INT NOT NULL,
    success TINYINT(1) NOT NULL DEFAULT 1,
    duration_ms BIGINT NOT NULL,
    operator_id BIGINT NULL,
    trace_id VARCHAR(64) NULL,
    error_message VARCHAR(512) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_perf_api_time ON oc_perf_api_log(created_at);
CREATE INDEX idx_perf_api_path_method ON oc_perf_api_log(request_path, request_method, created_at);
CREATE INDEX idx_perf_api_success ON oc_perf_api_log(success, created_at);

CREATE TABLE IF NOT EXISTS oc_perf_sql_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    data_source_name VARCHAR(64) NULL,
    sql_template LONGTEXT NULL,
    sql_type VARCHAR(16) NULL,
    elapsed_ms BIGINT NOT NULL,
    success TINYINT(1) NOT NULL DEFAULT 1,
    trace_id VARCHAR(64) NULL,
    request_path VARCHAR(256) NULL,
    error_message VARCHAR(512) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_perf_sql_time ON oc_perf_sql_log(created_at);
CREATE INDEX idx_perf_sql_elapsed ON oc_perf_sql_log(elapsed_ms, created_at);

CREATE TABLE IF NOT EXISTS oc_perf_minute_agg (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    metric_minute DATETIME(0) NOT NULL,
    metric_type VARCHAR(16) NOT NULL,
    metric_key VARCHAR(128) NOT NULL,
    total_count BIGINT NOT NULL DEFAULT 0,
    fail_count BIGINT NOT NULL DEFAULT 0,
    slow_count BIGINT NOT NULL DEFAULT 0,
    avg_cost_ms DECIMAL(12, 2) NOT NULL DEFAULT 0,
    max_cost_ms BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_perf_minute_agg ON oc_perf_minute_agg(metric_minute, metric_type, metric_key);

INSERT INTO oc_system_config(config_key, config_group, value_type, value_json, enabled, version_no, remark, created_at, updated_at)
VALUES
('admin.login.fail_threshold', 'SECURITY', 'NUMBER', '5', 1, 1, '后台登录失败锁定阈值', NOW(3), NOW(3)),
('admin.login.lock_minutes', 'SECURITY', 'NUMBER', '15', 1, 1, '后台登录锁定时长(分钟)', NOW(3), NOW(3)),
('admin.perf.api_slow_threshold_ms', 'PERF', 'NUMBER', '800', 1, 1, '慢接口阈值', NOW(3), NOW(3)),
('admin.perf.sql_slow_threshold_ms', 'PERF', 'NUMBER', '300', 1, 1, '慢SQL阈值', NOW(3), NOW(3)),
('admin.security.whitelist_roles', 'SECURITY', 'ARRAY', '["ADMIN"]', 1, 1, '启用IP白名单角色', NOW(3), NOW(3))
ON DUPLICATE KEY UPDATE updated_at = VALUES(updated_at);

INSERT INTO oc_admin_security_policy(role_code, whitelist_enabled, enabled, remark, created_at, updated_at)
VALUES
('ADMIN', 1, 1, '管理员默认启用白名单', NOW(3), NOW(3)),
('MANAGER', 0, 1, '物业经理默认不启用白名单', NOW(3), NOW(3)),
('STAFF', 0, 1, '物业员工默认不启用白名单', NOW(3), NOW(3))
ON DUPLICATE KEY UPDATE updated_at = VALUES(updated_at);
