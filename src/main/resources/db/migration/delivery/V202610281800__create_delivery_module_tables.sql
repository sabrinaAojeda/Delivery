CREATE TABLE couriers (
    id                  CHAR(36)     NOT NULL,
    user_id             CHAR(36)     NOT NULL,
    vehicle_type        VARCHAR(20)  NOT NULL,
    license_plate       VARCHAR(20)  NULL,
    availability_status VARCHAR(20)  NOT NULL DEFAULT 'OFFLINE',
    created_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_couriers PRIMARY KEY (id),
    CONSTRAINT uq_couriers_user_id UNIQUE (user_id),
    CONSTRAINT uq_couriers_license_plate UNIQUE (license_plate),
    CONSTRAINT chk_couriers_vehicle_type CHECK (
        vehicle_type IN ('BICYCLE', 'MOTORCYCLE', 'CAR')
    ),
    CONSTRAINT chk_couriers_availability CHECK (
        availability_status IN ('AVAILABLE', 'BUSY', 'OFFLINE')
    ),
    CONSTRAINT chk_couriers_plate_required CHECK (
        (vehicle_type = 'BICYCLE' AND license_plate IS NULL) OR
        (vehicle_type IN ('MOTORCYCLE', 'CAR') AND license_plate IS NOT NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_couriers_availability ON couriers (availability_status);

CREATE TABLE delivery_assignments (
    id                  CHAR(36)     NOT NULL,
    order_id            CHAR(36)     NOT NULL,
    courier_id          CHAR(36)     NOT NULL,
    current_status      VARCHAR(20)  NOT NULL DEFAULT 'ASSIGNED',
    assigned_at         TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    picked_up_at        TIMESTAMP(6) NULL,
    completed_at        TIMESTAMP(6) NULL,
    created_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    active_courier_lock CHAR(36) GENERATED ALWAYS AS (
        CASE
            WHEN current_status IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT') THEN courier_id
            ELSE NULL
        END
    ) VIRTUAL,

    CONSTRAINT pk_delivery_assignments PRIMARY KEY (id),
    CONSTRAINT uq_delivery_assignments_order_id UNIQUE (order_id),
    CONSTRAINT uq_delivery_assignments_active_courier UNIQUE (active_courier_lock),
    CONSTRAINT fk_assignments_courier FOREIGN KEY (courier_id)
        REFERENCES couriers (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_assignments_status CHECK (
        current_status IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')
    ),
    CONSTRAINT chk_assignments_dates CHECK (
        (picked_up_at IS NULL OR picked_up_at >= assigned_at) AND
        (completed_at IS NULL OR completed_at >= assigned_at)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_assignments_courier_status ON delivery_assignments (courier_id, current_status);

CREATE TABLE delivery_status_history (
    id            CHAR(36)     NOT NULL,
    assignment_id CHAR(36)     NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    notes         VARCHAR(255) NULL,
    changed_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_delivery_status_history PRIMARY KEY (id),
    CONSTRAINT fk_history_assignment FOREIGN KEY (assignment_id)
        REFERENCES delivery_assignments (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_history_status CHECK (
        status IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_history_assignment_date ON delivery_status_history (assignment_id, changed_at);

CREATE TABLE courier_commissions (
    id                CHAR(36)       NOT NULL,
    assignment_id     CHAR(36)       NOT NULL,
    courier_id        CHAR(36)       NOT NULL,
    commission_amount DECIMAL(10, 2) NOT NULL,
    payment_status    VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    paid_at           TIMESTAMP(6)   NULL,
    created_at        TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_courier_commissions PRIMARY KEY (id),
    CONSTRAINT uq_commissions_assignment UNIQUE (assignment_id),
    CONSTRAINT fk_commissions_assignment FOREIGN KEY (assignment_id)
        REFERENCES delivery_assignments (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_commissions_courier FOREIGN KEY (courier_id)
        REFERENCES couriers (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_commissions_amount_non_negative CHECK (
        commission_amount >= 0.00
    ),
    CONSTRAINT chk_commissions_payment_status CHECK (
        payment_status IN ('PENDING', 'PAID', 'VOIDED')
    ),
    CONSTRAINT chk_commissions_paid_at CHECK (
        (payment_status = 'PAID' AND paid_at IS NOT NULL) OR
        (payment_status IN ('PENDING', 'VOIDED') AND paid_at IS NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_commissions_courier_status ON courier_commissions (courier_id, payment_status);
