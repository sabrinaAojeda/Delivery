package org.jala.edu.delivery.application.usecase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.delivery.application.port.OrderRepositoryPort;
import org.jala.edu.delivery.domain.DateRange;
import org.jala.edu.delivery.domain.DeliveryOrder;
import org.jala.edu.delivery.domain.EarningsSummary;
import org.springframework.stereotype.Service;

@Service
public class GetRepartidorEarningsUseCase implements UseCase<String, EarningsSummary> {

    private final OrderRepositoryPort orderRepositoryPort;

    public GetRepartidorEarningsUseCase(OrderRepositoryPort orderRepositoryPort) {
        this.orderRepositoryPort = Objects.requireNonNull(
                orderRepositoryPort,
                "El puerto OrderRepositoryPort es obligatorio."
        );
    }

    @Override
    public EarningsSummary execute(String repartidorId) {
        if (repartidorId == null || repartidorId.isBlank()) {
            throw new IllegalArgumentException("El ID del repartidor no puede ser nulo ni vacío.");
        }

        List<DeliveryOrder> orders = orderRepositoryPort.findByRepartidorId(repartidorId.trim());
        if (orders == null || orders.isEmpty()) {
            return EarningsSummary.empty();
        }

        List<DeliveryOrder> deliveredOrders = orders.stream()
                .filter(Objects::nonNull)
                .filter(DeliveryOrder::isDelivered)
                .toList();

        return summarize(deliveredOrders);
    }

    public EarningsSummary execute(String repartidorId, DateRange dateRange) {
        if (repartidorId == null || repartidorId.isBlank()) {
            throw new IllegalArgumentException("El ID del repartidor no puede ser nulo ni vacío.");
        }
        Objects.requireNonNull(dateRange, "El rango de fechas es obligatorio.");

        List<DeliveryOrder> orders = orderRepositoryPort.findByRepartidorId(repartidorId.trim());
        if (orders == null || orders.isEmpty()) {
            return EarningsSummary.empty();
        }

        List<DeliveryOrder> filteredDeliveredOrders = orders.stream()
                .filter(Objects::nonNull)
                .filter(order -> order.isDeliveredWithin(dateRange))
                .toList();

        return summarize(filteredDeliveredOrders);
    }

    private EarningsSummary summarize(List<DeliveryOrder> deliveredOrders) {
        if (deliveredOrders.isEmpty()) {
            return EarningsSummary.empty();
        }

        BigDecimal totalEarnings = deliveredOrders.stream()
                .filter(DeliveryOrder::isPaid)
                .map(DeliveryOrder::commissionAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new EarningsSummary(totalEarnings, deliveredOrders.size());
    }
}
