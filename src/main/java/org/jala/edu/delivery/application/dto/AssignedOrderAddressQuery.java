package org.jala.edu.delivery.application.dto;

public record AssignedOrderAddressQuery(
        String orderId,
        String courierId
) {
}
