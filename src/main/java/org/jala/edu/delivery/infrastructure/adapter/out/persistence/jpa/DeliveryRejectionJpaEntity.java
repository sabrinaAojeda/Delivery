package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "delivery_rejections")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeliveryRejectionJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "assignment_id", length = 36, nullable = false)
    private String assignmentId;

    @Column(name = "order_id", length = 36, nullable = false)
    private String orderId;

    @Column(name = "courier_id", length = 36, nullable = false)
    private String courierId;

    @Column(name = "reason", length = 255, nullable = false)
    private String reason;

    @Column(name = "rejected_at", nullable = false)
    private LocalDateTime rejectedAt;

    public DeliveryRejectionJpaEntity(String id, String assignmentId, String orderId,
                                      String courierId, String reason, LocalDateTime rejectedAt) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.orderId = orderId;
        this.courierId = courierId;
        this.reason = reason;
        this.rejectedAt = rejectedAt;
    }
}
