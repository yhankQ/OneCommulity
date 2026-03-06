CREATE TABLE IF NOT EXISTS oc_vehicle (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    plate_no VARCHAR(32) NOT NULL,
    brand VARCHAR(64) NULL,
    model VARCHAR(64) NULL,
    color VARCHAR(32) NULL,
    house_no VARCHAR(64) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    audit_remark VARCHAR(255) NULL,
    bound_space_id BIGINT NULL,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_vehicle_plate_active ON oc_vehicle(plate_no, is_deleted);
CREATE INDEX idx_vehicle_owner_status ON oc_vehicle(owner_id, status, created_at);

CREATE TABLE IF NOT EXISTS oc_parking_space (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    space_code VARCHAR(64) NOT NULL,
    area_name VARCHAR(64) NULL,
    space_type VARCHAR(16) NOT NULL DEFAULT 'FIXED',
    status VARCHAR(16) NOT NULL DEFAULT 'VACANT',
    owner_id BIGINT NULL,
    current_vehicle_id BIGINT NULL,
    expire_at DATETIME(3) NULL,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_space_code ON oc_parking_space(space_code);
CREATE INDEX idx_space_status_type ON oc_parking_space(status, space_type, created_at);

CREATE TABLE IF NOT EXISTS oc_parking_reservation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    vehicle_id BIGINT NULL,
    plate_no VARCHAR(32) NULL,
    space_id BIGINT NULL,
    reserve_start_at DATETIME(3) NOT NULL,
    reserve_end_at DATETIME(3) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    note_text VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_reservation_owner_time ON oc_parking_reservation(owner_id, reserve_start_at, reserve_end_at);

CREATE TABLE IF NOT EXISTS oc_parking_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NULL,
    vehicle_id BIGINT NULL,
    plate_no VARCHAR(32) NOT NULL,
    space_id BIGINT NULL,
    entry_at DATETIME(3) NOT NULL,
    exit_at DATETIME(3) NULL,
    duration_minutes INT NOT NULL DEFAULT 0,
    fee_amount DECIMAL(10, 2) NOT NULL DEFAULT 0,
    pay_status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_parking_record_owner_entry ON oc_parking_record(owner_id, entry_at);
CREATE INDEX idx_parking_record_plate_entry ON oc_parking_record(plate_no, entry_at);

CREATE TABLE IF NOT EXISTS oc_parking_fee_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL,
    owner_id BIGINT NOT NULL,
    vehicle_id BIGINT NULL,
    order_type VARCHAR(16) NOT NULL DEFAULT 'TEMP',
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    due_at DATETIME(3) NULL,
    paid_at DATETIME(3) NULL,
    remark VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_fee_order_no ON oc_parking_fee_order(order_no);
CREATE INDEX idx_fee_order_owner_status ON oc_parking_fee_order(owner_id, status, created_at);

CREATE TABLE IF NOT EXISTS oc_vehicle_alert (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    alert_type VARCHAR(32) NOT NULL,
    plate_no VARCHAR(32) NOT NULL,
    owner_id BIGINT NULL,
    vehicle_id BIGINT NULL,
    space_id BIGINT NULL,
    alert_level VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    detail_text VARCHAR(512) NULL,
    handled_by BIGINT NULL,
    handled_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE INDEX idx_vehicle_alert_status_time ON oc_vehicle_alert(status, created_at);
CREATE INDEX idx_vehicle_alert_type_time ON oc_vehicle_alert(alert_type, created_at);

CREATE TABLE IF NOT EXISTS oc_vehicle_blacklist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plate_no VARCHAR(32) NOT NULL,
    reason_text VARCHAR(255) NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL
);

CREATE UNIQUE INDEX uk_vehicle_blacklist_plate ON oc_vehicle_blacklist(plate_no);
