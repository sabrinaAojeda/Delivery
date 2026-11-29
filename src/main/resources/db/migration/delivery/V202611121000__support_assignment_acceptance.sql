ALTER TABLE delivery_assignments
    ADD COLUMN accepted_at TIMESTAMP(6) NULL AFTER assigned_at;
