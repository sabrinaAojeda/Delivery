package org.jala.edu.delivery.application.port.in;

public record GetCourierCommissionHistoryQuery(String courierId) {

    public GetCourierCommissionHistoryQuery {
        if (courierId == null || courierId.isBlank()) {
            throw new IllegalArgumentException("El courier_id del repartidor autenticado es obligatorio.");
        }
        courierId = courierId.trim();
    }
}
