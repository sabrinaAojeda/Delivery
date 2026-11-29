package org.jala.edu.delivery.application.usecase;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.delivery.application.port.OrderRepositoryPort;
import org.jala.edu.delivery.application.port.in.GetOrderCommissionBreakdownQuery;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.domain.CommissionBreakdown;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.DeliveryOrder;
import org.jala.edu.delivery.domain.OrderNotDeliveredException;
import org.springframework.stereotype.Service;

@Service
public class GetOrderCommissionBreakdownUseCase
        implements UseCase<GetOrderCommissionBreakdownQuery, CommissionBreakdown> {

    private final OrderRepositoryPort orderRepositoryPort;
    private final CommissionHistoryRepositoryPort commissionHistoryRepositoryPort;

    public GetOrderCommissionBreakdownUseCase(
            OrderRepositoryPort orderRepositoryPort,
            CommissionHistoryRepositoryPort commissionHistoryRepositoryPort
    ) {
        this.orderRepositoryPort = Objects.requireNonNull(
                orderRepositoryPort,
                "El puerto OrderRepositoryPort es obligatorio."
        );
        this.commissionHistoryRepositoryPort = Objects.requireNonNull(
                commissionHistoryRepositoryPort,
                "El puerto CommissionHistoryRepositoryPort es obligatorio."
        );
    }

    @Override
    public CommissionBreakdown execute(GetOrderCommissionBreakdownQuery query) {
        Objects.requireNonNull(query, "La consulta de desglose de comisión no puede ser nula.");

        String courierId = query.courierId();
        String orderId = query.orderId();

        List<DeliveryOrder> orders = orderRepositoryPort.findByRepartidorId(courierId);
        Optional<DeliveryOrder> matchedOrder = (orders == null ? List.<DeliveryOrder>of() : orders).stream()
                .filter(Objects::nonNull)
                .filter(order -> orderId.equals(order.orderId()))
                .findFirst();

        if (matchedOrder.isPresent() && !matchedOrder.get().isDelivered()) {
            throw new OrderNotDeliveredException();
        }

        List<CommissionHistoryItem> history =
                commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc(courierId);
        Optional<CommissionHistoryItem> matchedHistory = (history == null ? List.<CommissionHistoryItem>of() : history).stream()
                .filter(Objects::nonNull)
                .filter(item -> orderId.equals(item.orderId()))
                .findFirst();

        if (matchedHistory.isPresent()) {
            return matchedHistory.get().toBreakdown();
        }

        if (matchedOrder.isPresent()) {
            return matchedOrder.get().toBreakdown();
        }

        throw new IllegalArgumentException(
                "No se encontró la entrega solicitada para el repartidor autenticado."
        );
    }
}
