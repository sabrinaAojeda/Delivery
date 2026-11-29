package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseEntityRepository;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.DeliveryAssignmentJpaEntity;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryAssignmentJpaRepository
        extends BaseEntityRepository<DeliveryAssignmentJpaEntity, String> {

    Optional<DeliveryAssignmentJpaEntity> findFirstByOrderIdOrderByAssignedAtDesc(String orderId);

    @Query("SELECT d FROM DeliveryAssignmentJpaEntity d " +
            "WHERE d.courierId = :courierId " +
            "AND d.currentStatus IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT')")
    Optional<DeliveryAssignmentJpaEntity> findActiveByCourierId(
            @Param("courierId") String courierId);


    @Query("SELECT d FROM DeliveryAssignmentJpaEntity d " +
            "WHERE d.orderId = :orderId " +
            "AND d.currentStatus IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT')")
    Optional<DeliveryAssignmentJpaEntity> findActiveByOrderId(
            @Param("orderId") String orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DeliveryAssignmentJpaEntity d " +
            "WHERE d.orderId = :orderId " +
            "AND d.currentStatus IN ('ASSIGNED', 'PICKED_UP', 'IN_TRANSIT')")
    Optional<DeliveryAssignmentJpaEntity> findActiveByOrderIdWithLock(
            @Param("orderId") String orderId);
}
