CREATE TABLE IF NOT EXISTS oc_ai_summary_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    module_code VARCHAR(64) NOT NULL,
    module_name VARCHAR(128) NOT NULL,
    provider_code VARCHAR(32) NULL,
    model_name VARCHAR(128) NULL,
    prompt_text LONGTEXT NULL,
    summary_markdown LONGTEXT NOT NULL,
    filters_json LONGTEXT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    INDEX idx_ai_summary_module_created (module_code, created_at DESC),
    INDEX idx_ai_summary_created (created_at DESC)
);
