package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import java.time.Instant;
import java.util.List;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseEntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourierCommissionJpaRepository
        extends BaseEntityRepository<CourierCommissionJpaEntity, String> {

    List<CourierCommissionJpaEntity> findByCourierIdOrderByAssignmentCompletedAtDesc(String courierId);

    @Query("""
            SELECT c
            FROM CourierCommissionJpaEntity c
            JOIN FETCH c.assignment a
            WHERE c.courierId = :courierId
              AND a.currentStatus = 'DELIVERED'
              AND c.paymentStatus IN ('PAID', 'PENDING')
            ORDER BY COALESCE(a.completedAt, c.createdAt) DESC
            """)
    List<CourierCommissionJpaEntity> findDeliveredByCourierId(@Param("courierId") String courierId);

    @Query("""
            SELECT c
            FROM CourierCommissionJpaEntity c
            JOIN FETCH c.assignment a
            WHERE c.courierId = :courierId
              AND a.currentStatus = 'DELIVERED'
              AND c.paymentStatus IN ('PAID', 'PENDING')
              AND a.completedAt IS NOT NULL
              AND a.completedAt >= :startInstant
              AND a.completedAt <= :endInstant
            ORDER BY a.completedAt DESC
            """)
    List<CourierCommissionJpaEntity> findDeliveredByCourierIdAndCompletedAtBetween(
            @Param("courierId") String courierId,
            @Param("startInstant") Instant startInstant,
            @Param("endInstant") Instant endInstant
    );
}
