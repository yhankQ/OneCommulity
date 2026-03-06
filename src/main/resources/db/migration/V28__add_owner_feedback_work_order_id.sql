ALTER TABLE owner_feedback
    ADD COLUMN work_order_id BIGINT NULL AFTER evaluated_at;

CREATE INDEX idx_owner_feedback_work_order_id ON owner_feedback (work_order_id);
