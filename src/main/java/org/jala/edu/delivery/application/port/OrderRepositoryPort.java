package org.jala.edu.delivery.application.port;

import java.time.LocalDateTime;
import java.util.List;
import org.jala.edu.delivery.domain.DeliveryOrder;

public interface OrderRepositoryPort {

    List<DeliveryOrder> findByRepartidorId(String repartidorId);

    default List<DeliveryOrder> findDeliveredByRepartidorIdAndDateRange(
            String repartidorId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
        return findByRepartidorId(repartidorId).stream()
                .filter(DeliveryOrder::isDelivered)
                .filter(order -> order.deliveredAt() != null
                        && !order.deliveredAt().isBefore(startDateTime)
                        && !order.deliveredAt().isAfter(endDateTime))
                .toList();
    }
}
