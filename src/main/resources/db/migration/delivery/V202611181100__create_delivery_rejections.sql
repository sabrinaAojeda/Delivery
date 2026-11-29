CREATE TABLE delivery_rejections (
    id            CHAR(36)     NOT NULL,
    assignment_id CHAR(36)     NOT NULL,
    order_id      CHAR(36)     NOT NULL,
    courier_id    CHAR(36)     NOT NULL,
    reason        VARCHAR(255) NOT NULL,
    rejected_at   TIMESTAMP(6) NOT NULL,
    created_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_delivery_rejections PRIMARY KEY (id),
    CONSTRAINT fk_rejections_assignment FOREIGN KEY (assignment_id)
        REFERENCES delivery_assignments (id) ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE INDEX idx_delivery_rejections_order_date
    ON delivery_rejections (order_id, rejected_at);
