ALTER TABLE delivery_assignments
    ADD COLUMN rejection_reason VARCHAR(255) NULL,
    ADD COLUMN rejected_at TIMESTAMP(6) NULL;