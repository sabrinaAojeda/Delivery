package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.sql.DataSource;
import org.jala.edu.core.infrastructure.config.ConditionalOnJpaPersistence;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryCommissionHistoryAdapter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnJpaPersistence
public class JpaCommissionHistoryRepositoryAdapter implements CommissionHistoryRepositoryPort {

    private static final String DEMO_COURIER_ID = "REP-001";
    private static final String DEFAULT_COURIER_UUID = "11111111-1111-1111-1111-111111111111";
    private static final BigDecimal DEFAULT_COMMISSION_AMOUNT = new BigDecimal("2500.00");

    private static final String FIND_HISTORY_BY_COURIER_JPQL = """
            SELECT c
            FROM CourierCommissionJpaEntity c
            JOIN FETCH c.assignment a
            WHERE c.courierId = :courierId
              AND a.currentStatus = 'DELIVERED'
              AND c.paymentStatus IN ('PAID', 'PENDING')
            ORDER BY COALESCE(a.completedAt, c.createdAt) DESC
            """;

    private static final String FIND_ACTIVE_ASSIGNMENTS_BY_COURIER_JPQL = """
            SELECT a
            FROM DeliveryAssignmentJpaEntity a
            WHERE a.courierId = :courierId
              AND a.currentStatus IN ('PICKED_UP', 'IN_TRANSIT', 'ASSIGNED')
            ORDER BY COALESCE(a.pickedUpAt, a.acceptedAt, a.assignedAt) DESC
            """;

    private static final String FIND_HISTORY_BY_COURIER_AND_DATES_JPQL = """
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
            """;

    private static final String FIND_HISTORY_BY_COURIER_SQL = """
            SELECT a.order_id,
                   COALESCE(a.completed_at, c.created_at) AS delivered_at,
                   c.commission_amount,
                   c.base_fare,
                   c.tips_amount,
                   c.attendance_bonus,
                   c.payment_status
            FROM courier_commissions c
            INNER JOIN delivery_assignments a ON a.id = c.assignment_id
            WHERE c.courier_id = ?
              AND a.current_status = 'DELIVERED'
              AND c.payment_status IN ('PAID', 'PENDING')
            ORDER BY COALESCE(a.completed_at, c.created_at) DESC
            """;

    private final CourierCommissionJpaRepository repository;
    private final EntityManager entityManager;
    private final DataSource dataSource;
    private final InMemoryCommissionHistoryAdapter fallbackAdapter = new InMemoryCommissionHistoryAdapter();

    public JpaCommissionHistoryRepositoryAdapter(EntityManager entityManager) {
        this.repository = null;
        this.entityManager = Objects.requireNonNull(entityManager, "EntityManager no puede ser nulo.");
        this.dataSource = null;
    }

    @Autowired
    public JpaCommissionHistoryRepositoryAdapter(
            ObjectProvider<CourierCommissionJpaRepository> repositoryProvider,
            ObjectProvider<EntityManager> entityManagerProvider,
            ObjectProvider<DataSource> dataSourceProvider
    ) {
        this.repository = repositoryProvider.getIfAvailable();
        this.entityManager = entityManagerProvider.getIfAvailable();
        this.dataSource = dataSourceProvider.getIfAvailable();
    }

    @Override
    public List<CommissionHistoryItem> findByCourierIdOrderByDeliveredAtDesc(String courierId) {
        if (courierId == null || courierId.isBlank()) {
            return List.of();
        }
        String normalizedCourierId = courierId.trim();

        List<CommissionHistoryItem> result = null;
        if (repository != null) {
            result = new ArrayList<>(repository.findDeliveredByCourierId(normalizedCourierId).stream()
                    .map(this::toDomainItem)
                    .toList());
        } else if (entityManager != null) {
            result = new ArrayList<>(queryWithEntityManager(normalizedCourierId));
        } else if (dataSource != null) {
            result = new ArrayList<>(queryWithDataSource(normalizedCourierId));
        }

        if (result != null) {
            appendActiveAssignmentsAsPending(normalizedCourierId, result);
            if (result.isEmpty() && isDemoCourier(normalizedCourierId)) {
                return fallbackAdapter.findByCourierIdOrderByDeliveredAtDesc(normalizedCourierId);
            }
            result.sort(Comparator.comparing(CommissionHistoryItem::deliveredAt).reversed());
            return List.copyOf(result);
        }
        return fallbackAdapter.findByCourierIdOrderByDeliveredAtDesc(normalizedCourierId);
    }

    private void appendActiveAssignmentsAsPending(String courierId, List<CommissionHistoryItem> targetList) {
        if (entityManager == null) {
            return;
        }
        Set<String> seenOrderIds = new HashSet<>();
        for (CommissionHistoryItem existing : targetList) {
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
                targetList.add(new CommissionHistoryItem(
                        assignment.getOrderId(),
                        referenceDateTime,
                        DEFAULT_COMMISSION_AMOUNT,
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
    public List<CommissionHistoryItem> findByCourierIdAndDateRangeOrderByDeliveredAtDesc(
            String courierId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
        if (courierId == null || courierId.isBlank() || startDateTime == null || endDateTime == null) {
            return List.of();
        }
        String normalizedCourierId = courierId.trim();
        Instant startInstant = startDateTime.atZone(ZoneId.systemDefault()).toInstant();
        Instant endInstant = endDateTime.atZone(ZoneId.systemDefault()).toInstant();

        List<CommissionHistoryItem> result = null;
        if (repository != null) {
            result = repository.findDeliveredByCourierIdAndCompletedAtBetween(
                            normalizedCourierId,
                            startInstant,
                            endInstant
                    ).stream()
                    .map(this::toDomainItem)
                    .toList();
        } else if (entityManager != null) {
            result = entityManager
                    .createQuery(FIND_HISTORY_BY_COURIER_AND_DATES_JPQL, CourierCommissionJpaEntity.class)
                    .setParameter("courierId", normalizedCourierId)
                    .setParameter("startInstant", startInstant)
                    .setParameter("endInstant", endInstant)
                    .getResultList()
                    .stream()
                    .map(this::toDomainItem)
                    .toList();
        }

        if (result != null) {
            if (result.isEmpty() && isDemoCourier(normalizedCourierId)) {
                return fallbackAdapter.findByCourierIdAndDateRangeOrderByDeliveredAtDesc(
                        normalizedCourierId,
                        startDateTime,
                        endDateTime
                );
            }
            return result;
        }
        return fallbackAdapter.findByCourierIdAndDateRangeOrderByDeliveredAtDesc(
                normalizedCourierId,
                startDateTime,
                endDateTime
        );
    }

    private boolean isDemoCourier(String courierId) {
        return DEMO_COURIER_ID.equalsIgnoreCase(courierId) || DEFAULT_COURIER_UUID.equalsIgnoreCase(courierId);
    }

    private List<CommissionHistoryItem> queryWithEntityManager(String courierId) {
        List<CourierCommissionJpaEntity> entities = entityManager
                .createQuery(FIND_HISTORY_BY_COURIER_JPQL, CourierCommissionJpaEntity.class)
                .setParameter("courierId", courierId)
                .getResultList();

        return entities.stream()
                .map(this::toDomainItem)
                .toList();
    }

    private List<CommissionHistoryItem> queryWithDataSource(String courierId) {
        List<CommissionHistoryItem> items = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_HISTORY_BY_COURIER_SQL)) {

            statement.setString(1, courierId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Timestamp timestamp = resultSet.getTimestamp("delivered_at");
                    LocalDateTime deliveredAt = timestamp != null
                            ? timestamp.toLocalDateTime()
                            : LocalDateTime.now();

                    BigDecimal commissionAmount = resultSet.getBigDecimal("commission_amount");
                    BigDecimal baseFare = resultSet.getBigDecimal("base_fare");
                    BigDecimal tipsAmount = resultSet.getBigDecimal("tips_amount");
                    BigDecimal attendanceBonus = resultSet.getBigDecimal("attendance_bonus");

                    BigDecimal safeBase = baseFare != null ? baseFare : BigDecimal.ZERO;
                    BigDecimal safeTips = tipsAmount != null ? tipsAmount : BigDecimal.ZERO;
                    BigDecimal safeBonus = attendanceBonus != null ? attendanceBonus : BigDecimal.ZERO;
                    if (safeBase.add(safeTips).add(safeBonus).compareTo(BigDecimal.ZERO) == 0 && commissionAmount != null) {
                        safeBase = commissionAmount;
                    }

                    items.add(new CommissionHistoryItem(
                            resultSet.getString("order_id"),
                            deliveredAt,
                            commissionAmount,
                            PaymentStatus.PAID,
                            safeBase,
                            safeTips,
                            safeBonus
                    ));
                }
            }
            return List.copyOf(items);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Error al consultar el historial de comisiones en MySQL para courier_id=" + courierId,
                    exception
            );
        }
    }

    private CommissionHistoryItem toDomainItem(CourierCommissionJpaEntity entity) {
        DeliveryAssignmentJpaEntity assignment = entity.getAssignment();
        Instant deliveryInstant = assignment.getCompletedAt() != null
                ? assignment.getCompletedAt()
                : entity.getCreatedAt();

        LocalDateTime deliveredAt = LocalDateTime.ofInstant(deliveryInstant, ZoneId.systemDefault());
        PaymentStatus paymentStatus = "DELIVERED".equalsIgnoreCase(assignment.getCurrentStatus())
                ? PaymentStatus.PAID
                : PaymentStatus.fromCode(entity.getPaymentStatus());

        BigDecimal baseFare = entity.getBaseFare() != null ? entity.getBaseFare() : BigDecimal.ZERO;
        BigDecimal tipsAmount = entity.getTipsAmount() != null ? entity.getTipsAmount() : BigDecimal.ZERO;
        BigDecimal attendanceBonus = entity.getAttendanceBonus() != null ? entity.getAttendanceBonus() : BigDecimal.ZERO;
        if (baseFare.add(tipsAmount).add(attendanceBonus).compareTo(BigDecimal.ZERO) == 0
                && entity.getCommissionAmount() != null) {
            baseFare = entity.getCommissionAmount();
        }

        return new CommissionHistoryItem(
                assignment.getOrderId(),
                deliveredAt,
                entity.getCommissionAmount(),
                paymentStatus,
                baseFare,
                tipsAmount,
                attendanceBonus
        );
    }
}
