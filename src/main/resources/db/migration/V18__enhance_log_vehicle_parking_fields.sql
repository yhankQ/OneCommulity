ALTER TABLE oc_staff_operation_log
    ADD COLUMN user_agent VARCHAR(512) NULL;

ALTER TABLE oc_vehicle
    ADD COLUMN plate_type VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN photo_url VARCHAR(255) NULL;

ALTER TABLE oc_parking_space
    ADD COLUMN area_building VARCHAR(64) NULL,
    ADD COLUMN area_floor VARCHAR(32) NULL,
    ADD COLUMN area_zone VARCHAR(64) NULL;

CREATE INDEX idx_vehicle_plate_type ON oc_vehicle(plate_type, status, created_at);
