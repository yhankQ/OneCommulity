CREATE TABLE IF NOT EXISTS oc_system_config_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_key VARCHAR(128) NOT NULL,
    config_group VARCHAR(64) NOT NULL,
    value_type VARCHAR(16) NOT NULL,
    value_json LONGTEXT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    version_no BIGINT NOT NULL,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_system_config_history_key_ver ON oc_system_config_history(config_key, version_no);
CREATE INDEX idx_system_config_history_key_time ON oc_system_config_history(config_key, created_at);
