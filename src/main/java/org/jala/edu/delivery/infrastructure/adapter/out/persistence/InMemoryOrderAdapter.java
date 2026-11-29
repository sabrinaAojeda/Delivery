package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.jala.edu.core.infrastructure.config.ConditionalOnInMemoryPersistence;
import org.jala.edu.delivery.application.port.OrderRepositoryPort;
import org.jala.edu.delivery.domain.DeliveryOrder;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnInMemoryPersistence
public class InMemoryOrderAdapter implements OrderRepositoryPort {

    private final Map<String, List<DeliveryOrder>> ordersByRepartidor;

    public InMemoryOrderAdapter() {
        List<DeliveryOrder> defaultOrders = List.of(
                new DeliveryOrder(
                        "ORD-101",
                        "Pedido entregado",
                        new BigDecimal("1500.00"),
                        "REP-001",
                        LocalDateTime.of(2026, 10, 5, 14, 15),
                        PaymentStatus.PAID,
                        new BigDecimal("1500.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("0.00")
                ),
                new DeliveryOrder(
                        "ORD-102",
                        "Pedido entregado",
                        new BigDecimal("2000.00"),
                        "REP-001",
                        LocalDateTime.of(2026, 10, 12, 19, 40),
                        PaymentStatus.PAID,
                        new BigDecimal("1200.00"),
                        new BigDecimal("500.00"),
                        new BigDecimal("300.00")
                ),
                new DeliveryOrder(
                        "ORD-103",
                        "Pedido entregado",
                        new BigDecimal("1800.00"),
                        "REP-001",
                        LocalDateTime.of(2026, 10, 28, 12, 30),
                        PaymentStatus.PENDING,
                        new BigDecimal("1260.00"),
                        new BigDecimal("360.00"),
                        new BigDecimal("180.00")
                ),
                new DeliveryOrder(
                        "ORD-104",
                        "Pedido retirado",
                        new BigDecimal("1200.00"),
                        "REP-001",
                        LocalDateTime.of(2026, 10, 10, 11, 0),
                        PaymentStatus.PENDING
                )
        );
        this.ordersByRepartidor = Map.of(
                "REP-001", defaultOrders,
                "11111111-1111-1111-1111-111111111111", defaultOrders,
                "REP-002", Collections.emptyList()
        );
    }

    public InMemoryOrderAdapter(Map<String, List<DeliveryOrder>> ordersByRepartidor) {
        this.ordersByRepartidor = Map.copyOf(ordersByRepartidor);
    }

    @Override
    public List<DeliveryOrder> findByRepartidorId(String repartidorId) {
        if (repartidorId == null) {
            return Collections.emptyList();
        }
        return ordersByRepartidor.getOrDefault(repartidorId, Collections.emptyList());
    }
}
