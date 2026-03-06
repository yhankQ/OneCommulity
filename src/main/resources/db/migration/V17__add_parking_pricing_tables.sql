CREATE TABLE IF NOT EXISTS oc_parking_fee_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_name VARCHAR(64) NOT NULL,
    rule_type VARCHAR(16) NOT NULL,
    price_amount DECIMAL(10, 2) NOT NULL,
    unit_text VARCHAR(32) NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_fee_rule_type_enabled ON oc_parking_fee_rule(rule_type, enabled, created_at);

CREATE TABLE IF NOT EXISTS oc_parking_discount_campaign (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    campaign_name VARCHAR(64) NOT NULL,
    discount_type VARCHAR(16) NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    min_amount DECIMAL(10, 2) NULL,
    start_at DATETIME(3) NOT NULL,
    end_at DATETIME(3) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_discount_enabled_time ON oc_parking_discount_campaign(enabled, start_at, end_at);
