package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseJpaEntity;

@Entity
@Table(name = "courier_commissions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourierCommissionJpaEntity extends BaseJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false, unique = true)
    private DeliveryAssignmentJpaEntity assignment;

    @Column(name = "courier_id", length = 36, nullable = false)
    private String courierId;

    @Column(name = "commission_amount", precision = 10, scale = 2, nullable = false)
    private BigDecimal commissionAmount;

    @Column(name = "base_fare", precision = 10, scale = 2, nullable = false)
    private BigDecimal baseFare = BigDecimal.ZERO;

    @Column(name = "tips_amount", precision = 10, scale = 2, nullable = false)
    private BigDecimal tipsAmount = BigDecimal.ZERO;

    @Column(name = "attendance_bonus", precision = 10, scale = 2, nullable = false)
    private BigDecimal attendanceBonus = BigDecimal.ZERO;

    @Column(name = "payment_status", length = 20, nullable = false)
    private String paymentStatus;

    @Column(name = "paid_at")
    private Instant paidAt;

    public CourierCommissionJpaEntity(
            String id,
            DeliveryAssignmentJpaEntity assignment,
            String courierId,
            BigDecimal commissionAmount,
            String paymentStatus,
            Instant paidAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(
                id,
                assignment,
                courierId,
                commissionAmount,
                commissionAmount != null ? commissionAmount : BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                paymentStatus,
                paidAt,
                createdAt,
                updatedAt
        );
    }

    public CourierCommissionJpaEntity(
            String id,
            DeliveryAssignmentJpaEntity assignment,
            String courierId,
            BigDecimal commissionAmount,
            BigDecimal baseFare,
            BigDecimal tipsAmount,
            BigDecimal attendanceBonus,
            String paymentStatus,
            Instant paidAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        super(createdAt, updatedAt);
        this.id = id;
        this.assignment = assignment;
        this.courierId = courierId;
        this.commissionAmount = commissionAmount;
        this.baseFare = baseFare != null ? baseFare : (commissionAmount != null ? commissionAmount : BigDecimal.ZERO);
        this.tipsAmount = tipsAmount != null ? tipsAmount : BigDecimal.ZERO;
        this.attendanceBonus = attendanceBonus != null ? attendanceBonus : BigDecimal.ZERO;
        this.paymentStatus = paymentStatus;
        this.paidAt = paidAt;
    }
}
