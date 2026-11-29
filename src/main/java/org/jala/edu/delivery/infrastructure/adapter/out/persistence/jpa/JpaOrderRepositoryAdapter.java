package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jala.edu.core.infrastructure.config.ConditionalOnJpaPersistence;
import org.jala.edu.delivery.application.port.OrderRepositoryPort;
import org.jala.edu.delivery.domain.DeliveryOrder;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryOrderAdapter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnJpaPersistence
public class JpaOrderRepositoryAdapter implements OrderRepositoryPort {

    private static final String DEMO_COURIER_ID = "REP-001";
    private static final String DEFAULT_COURIER_UUID = "11111111-1111-1111-1111-111111111111";
    private static final BigDecimal DEFAULT_COMMISSION_AMOUNT = new BigDecimal("2500.00");

    private static final String FIND_ACTIVE_ASSIGNMENTS_BY_COURIER_JPQL = """
            SELECT a
            FROM DeliveryAssignmentJpaEntity a
            WHERE a.courierId = :courierId
              AND a.currentStatus IN ('PICKED_UP', 'IN_TRANSIT', 'ASSIGNED')
            ORDER BY COALESCE(a.pickedUpAt, a.acceptedAt, a.assignedAt) DESC
            """;

    private final CourierCommissionJpaRepository repository;
    private final EntityManager entityManager;
    private final InMemoryOrderAdapter fallbackAdapter = new InMemoryOrderAdapter();

    public JpaOrderRepositoryAdapter(ObjectProvider<CourierCommissionJpaRepository> repositoryProvider) {
        this(repositoryProvider, null);
    }

    @Autowired
    public JpaOrderRepositoryAdapter(
            ObjectProvider<CourierCommissionJpaRepository> repositoryProvider,
            ObjectProvider<EntityManager> entityManagerProvider
    ) {
        this.repository = repositoryProvider != null ? repositoryProvider.getIfAvailable() : null;
        this.entityManager = entityManagerProvider != null ? entityManagerProvider.getIfAvailable() : null;
    }

    @Override
    public List<DeliveryOrder> findByRepartidorId(String repartidorId) {
        if (repartidorId == null || repartidorId.isBlank()) {
            return List.of();
        }
        String normalizedId = repartidorId.trim();
        if (repository == null) {
            return fallbackAdapter.findByRepartidorId(normalizedId);
        }
        List<DeliveryOrder> dbOrders = new ArrayList<>(repository.findDeliveredByCourierId(normalizedId).stream()
                .map(this::toDomainOrder)
                .toList());
        appendActiveAssignments(normalizedId, dbOrders);
        if (dbOrders.isEmpty() && isDemoCourier(normalizedId)) {
            return fallbackAdapter.findByRepartidorId(normalizedId);
        }
        return List.copyOf(dbOrders);
    }

    private void appendActiveAssignments(String courierId, List<DeliveryOrder> targetList) {
        if (entityManager == null) {
            return;
        }
        Set<String> seenOrderIds = new HashSet<>();
        for (DeliveryOrder existing : targetList) {
            seenOrderIds.add(existing.orderId());
        }

        List<DeliveryAssignmentJpaEntity> activeAssignments = entityManager
                .createQuery(FIND_ACTIVE_ASSIGNMENTS_BY_COURIER_JPQL, DeliveryAssignmentJpaEntity.class)
                .setParameter("courierId", courierId)
                .getResultList();

        for (DeliveryAssignmentJpaEntity assignment : activeAssignments) {
            if (assignment.getOrderId() != null && seenOrderIds.add(assignment.getOrderId())) {
                Instant referenceInstant = firstNonNull(
                        assignment.getPickedUpAt(),
                        assignment.getAcceptedAt(),
                        assignment.getAssignedAt(),
                        Instant.now()
                );
                LocalDateTime referenceDateTime = LocalDateTime.ofInstant(referenceInstant, ZoneId.systemDefault());
                targetList.add(new DeliveryOrder(
                        assignment.getOrderId(),
                        "En ruta",
                        DEFAULT_COMMISSION_AMOUNT,
                        courierId,
                        referenceDateTime,
                        PaymentStatus.PENDING,
                        DEFAULT_COMMISSION_AMOUNT,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO
                ));
            }
        }
    }

    private Instant firstNonNull(Instant... instants) {
        for (Instant candidate : instants) {
            if (candidate != null) {
                return candidate;
            }
        }
        return Instant.now();
    }

    @Override
    public List<DeliveryOrder> findDeliveredByRepartidorIdAndDateRange(
            String repartidorId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
        if (repartidorId == null || repartidorId.isBlank() || startDateTime == null || endDateTime == null) {
            return List.of();
        }
        String normalizedId = repartidorId.trim();
        if (repository == null) {
            return fallbackAdapter.findDeliveredByRepartidorIdAndDateRange(normalizedId, startDateTime, endDateTime);
        }
        Instant startInstant = startDateTime.atZone(ZoneId.systemDefault()).toInstant();
        Instant endInstant = endDateTime.atZone(ZoneId.systemDefault()).toInstant();
        List<DeliveryOrder> dbOrders = repository.findDeliveredByCourierIdAndCompletedAtBetween(
                        normalizedId,
                        startInstant,
                        endInstant
                ).stream()
                .map(this::toDomainOrder)
                .toList();
        if (dbOrders.isEmpty() && isDemoCourier(normalizedId)) {
            return fallbackAdapter.findDeliveredByRepartidorIdAndDateRange(normalizedId, startDateTime, endDateTime);
        }
        return dbOrders;
    }

    private boolean isDemoCourier(String courierId) {
        return DEMO_COURIER_ID.equalsIgnoreCase(courierId) || DEFAULT_COURIER_UUID.equalsIgnoreCase(courierId);
    }

    private DeliveryOrder toDomainOrder(CourierCommissionJpaEntity entity) {
        DeliveryAssignmentJpaEntity assignment = entity.getAssignment();
        Instant deliveryInstant = assignment.getCompletedAt() != null
                ? assignment.getCompletedAt()
                : entity.getCreatedAt();
        LocalDateTime deliveredAt = deliveryInstant != null
                ? LocalDateTime.ofInstant(deliveryInstant, ZoneId.systemDefault())
                : null;
        String mappedStatus = "DELIVERED".equalsIgnoreCase(assignment.getCurrentStatus())
                ? DeliveryOrder.DELIVERED_STATUS
                : assignment.getCurrentStatus();

        BigDecimal baseFare = entity.getBaseFare() != null ? entity.getBaseFare() : BigDecimal.ZERO;
        BigDecimal tipsAmount = entity.getTipsAmount() != null ? entity.getTipsAmount() : BigDecimal.ZERO;
        BigDecimal attendanceBonus = entity.getAttendanceBonus() != null ? entity.getAttendanceBonus() : BigDecimal.ZERO;
        if (baseFare.add(tipsAmount).add(attendanceBonus).compareTo(BigDecimal.ZERO) == 0
                && entity.getCommissionAmount() != null) {
            baseFare = entity.getCommissionAmount();
        }

        PaymentStatus resolvedPaymentStatus = "DELIVERED".equalsIgnoreCase(assignment.getCurrentStatus())
                ? PaymentStatus.PAID
                : PaymentStatus.fromCode(entity.getPaymentStatus());

        return new DeliveryOrder(
                assignment.getOrderId(),
                mappedStatus,
                entity.getCommissionAmount(),
                entity.getCourierId(),
                deliveredAt,
                resolvedPaymentStatus,
                baseFare,
                tipsAmount,
                attendanceBonus
        );
    }
}
