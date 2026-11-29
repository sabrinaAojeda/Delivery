package org.jala.edu.delivery.application.port.in;

import java.util.Objects;

public record GetOrderCommissionBreakdownQuery(
        String courierId,
        String orderId
) {

    public GetOrderCommissionBreakdownQuery {
        Objects.requireNonNull(courierId, "El ID del repartidor no puede ser nulo.");
        Objects.requireNonNull(orderId, "El ID del pedido no puede ser nulo.");

        String normalizedCourierId = courierId.trim();
        String normalizedOrderId = orderId.trim();

        if (normalizedCourierId.isEmpty()) {
            throw new IllegalArgumentException("El ID del repartidor no puede estar vacío.");
        }
        if (normalizedOrderId.isEmpty()) {
            throw new IllegalArgumentException("El ID del pedido no puede estar vacío.");
        }

        courierId = normalizedCourierId;
        orderId = normalizedOrderId;
    }
}
