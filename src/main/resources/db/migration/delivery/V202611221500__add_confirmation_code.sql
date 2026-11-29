ALTER TABLE delivery_assignments
    ADD COLUMN confirmation_code VARCHAR(10) NULL,
    ADD COLUMN failed_attempts INT NOT NULL DEFAULT 0;