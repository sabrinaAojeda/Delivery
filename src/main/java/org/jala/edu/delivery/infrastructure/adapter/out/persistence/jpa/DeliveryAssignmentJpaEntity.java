package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseJpaEntity;

@Entity
@Table(name = "delivery_assignments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeliveryAssignmentJpaEntity extends BaseJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "order_id", length = 36, nullable = false, unique = true)
    private String orderId;

    @Column(name = "courier_id", length = 36, nullable = false)
    private String courierId;

    @Column(name = "current_status", length = 20, nullable = false)
    private String currentStatus;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    @Column(name = "confirmation_code", length = 10)
    private String confirmationCode;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    public DeliveryAssignmentJpaEntity(
        String id, String orderId, String courierId, String currentStatus,
        Instant assignedAt, Instant acceptedAt, Instant pickedUpAt, Instant completedAt,
        String rejectionReason, Instant rejectedAt, String confirmationCode, int failedAttempts,
        Instant createdAt, Instant updatedAt
    ) {
        super(createdAt, updatedAt);
        this.id = id;
        this.orderId = orderId;
        this.courierId = courierId;
        this.currentStatus = currentStatus;
        this.assignedAt = assignedAt;
        this.acceptedAt = acceptedAt;
        this.pickedUpAt = pickedUpAt;
        this.completedAt = completedAt;
        this.rejectionReason = rejectionReason;
        this.rejectedAt = rejectedAt;
        this.confirmationCode = confirmationCode;
        this.failedAttempts = failedAttempts;
    }
}
