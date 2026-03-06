CREATE TABLE oc_ai_provider_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    provider_code VARCHAR(32) NOT NULL,
    base_url VARCHAR(255) NOT NULL,
    model_name VARCHAR(128) NOT NULL,
    api_key VARCHAR(512) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    is_active TINYINT(1) NOT NULL DEFAULT 0,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_ai_provider_code (provider_code)
);

INSERT INTO oc_ai_provider_config(provider_code, base_url, model_name, api_key, enabled, is_active, remark, created_at, updated_at)
VALUES
('OPENAI', 'https://api.openai.com/v1', 'gpt-4o-mini', '', 0, 0, '请在后台补充 API Key', NOW(3), NOW(3)),
('MINIMAX', 'https://api.minimax.chat/v1', 'abab6.5s-chat', '', 0, 0, '请在后台补充 API Key', NOW(3), NOW(3));
