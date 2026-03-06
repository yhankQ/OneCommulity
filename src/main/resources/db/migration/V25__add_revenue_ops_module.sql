CREATE TABLE IF NOT EXISTS oc_revenue_project (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_name VARCHAR(128) NOT NULL,
    business_type VARCHAR(16) NOT NULL,
    building_name VARCHAR(64) NULL,
    area_name VARCHAR(64) NULL,
    owner_user_id BIGINT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_rev_project_type_status ON oc_revenue_project(business_type, status, created_at);
CREATE INDEX idx_rev_project_area ON oc_revenue_project(area_name, building_name);

CREATE TABLE IF NOT EXISTS oc_revenue_resource_point (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    point_code VARCHAR(64) NOT NULL,
    point_name VARCHAR(128) NULL,
    location_text VARCHAR(255) NULL,
    spec_text VARCHAR(255) NULL,
    unit_price DECIMAL(12, 2) NULL,
    pricing_strategy VARCHAR(255) NULL,
    rentable_status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_rev_point_code ON oc_revenue_resource_point(point_code);
CREATE INDEX idx_rev_point_project_status ON oc_revenue_resource_point(project_id, rentable_status, created_at);

CREATE TABLE IF NOT EXISTS oc_revenue_contract (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_no VARCHAR(64) NOT NULL,
    party_name VARCHAR(128) NOT NULL,
    business_type VARCHAR(16) NOT NULL,
    project_id BIGINT NOT NULL,
    resource_point_id BIGINT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    billing_cycle VARCHAR(16) NOT NULL DEFAULT 'MONTH',
    amount_rule VARCHAR(16) NOT NULL DEFAULT 'FIXED',
    amount_value DECIMAL(12, 2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    activated_at DATETIME(3) NULL,
    terminated_at DATETIME(3) NULL,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_rev_contract_no ON oc_revenue_contract(contract_no);
CREATE INDEX idx_rev_contract_status ON oc_revenue_contract(status, business_type, created_at);
CREATE INDEX idx_rev_contract_project ON oc_revenue_contract(project_id, resource_point_id);

CREATE TABLE IF NOT EXISTS oc_revenue_receivable (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL,
    project_id BIGINT NOT NULL,
    business_type VARCHAR(16) NOT NULL,
    period_year INT NOT NULL,
    period_month INT NOT NULL,
    period_start_date DATE NOT NULL,
    period_end_date DATE NOT NULL,
    due_date DATE NULL,
    receivable_amount DECIMAL(12, 2) NOT NULL,
    received_amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_rev_receivable_period ON oc_revenue_receivable(contract_id, period_year, period_month);
CREATE INDEX idx_rev_receivable_stats ON oc_revenue_receivable(project_id, business_type, period_year, period_month);
CREATE INDEX idx_rev_receivable_status ON oc_revenue_receivable(status, due_date);

CREATE TABLE IF NOT EXISTS oc_revenue_receipt (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL,
    project_id BIGINT NOT NULL,
    business_type VARCHAR(16) NOT NULL,
    receivable_id BIGINT NULL,
    period_year INT NOT NULL,
    period_month INT NOT NULL,
    receipt_date DATETIME(3) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    pay_method VARCHAR(32) NULL,
    voucher_no VARCHAR(64) NULL,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_rev_receipt_receipt_date ON oc_revenue_receipt(receipt_date);
CREATE INDEX idx_rev_receipt_stats ON oc_revenue_receipt(project_id, business_type, period_year, period_month);
CREATE INDEX idx_rev_receipt_contract ON oc_revenue_receipt(contract_id, receivable_id);
