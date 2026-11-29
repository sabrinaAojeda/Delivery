package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.jala.edu.core.infrastructure.config.ConditionalOnInMemoryPersistence;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnInMemoryPersistence
public class InMemoryCommissionHistoryAdapter implements CommissionHistoryRepositoryPort {

    private static final Comparator<CommissionHistoryItem> BY_DELIVERED_AT_DESC =
            Comparator.comparing(CommissionHistoryItem::deliveredAt).reversed();

    private final Map<String, List<CommissionHistoryItem>> historyByCourierId;

    public InMemoryCommissionHistoryAdapter() {
        List<CommissionHistoryItem> defaultHistory = List.of(
                new CommissionHistoryItem(
                        "ORD-101",
                        LocalDateTime.of(2026, 10, 5, 14, 15),
                        new BigDecimal("1500.00"),
                        PaymentStatus.PAID,
                        new BigDecimal("1500.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("0.00")
                ),
                new CommissionHistoryItem(
                        "ORD-102",
                        LocalDateTime.of(2026, 10, 12, 19, 40),
                        new BigDecimal("2000.00"),
                        PaymentStatus.PAID,
                        new BigDecimal("1200.00"),
                        new BigDecimal("500.00"),
                        new BigDecimal("300.00")
                ),
                new CommissionHistoryItem(
                        "ORD-103",
                        LocalDateTime.of(2026, 10, 28, 12, 30),
                        new BigDecimal("1800.00"),
                        PaymentStatus.PENDING,
                        new BigDecimal("1260.00"),
                        new BigDecimal("360.00"),
                        new BigDecimal("180.00")
                )
        );
        this.historyByCourierId = Map.of(
                "REP-001", defaultHistory,
                "11111111-1111-1111-1111-111111111111", defaultHistory,
                "REP-002", Collections.emptyList()
        );
    }

    public InMemoryCommissionHistoryAdapter(Map<String, List<CommissionHistoryItem>> historyByCourierId) {
        this.historyByCourierId = Map.copyOf(historyByCourierId);
    }

    @Override
    public List<CommissionHistoryItem> findByCourierIdOrderByDeliveredAtDesc(String courierId) {
        if (courierId == null || courierId.isBlank()) {
            return List.of();
        }
        return historyByCourierId.getOrDefault(courierId.trim(), List.of())
                .stream()
                .sorted(BY_DELIVERED_AT_DESC)
                .toList();
    }
}
