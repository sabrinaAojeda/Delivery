package org.jala.edu.delivery.domain;

import org.jala.edu.core.domain.exception.DomainException;

public class OrderNotDeliveredException extends DomainException {

    public static final String ORDER_NOT_DELIVERED_MESSAGE =
            "El cálculo definitivo y la barra de porcentajes solo están disponibles para entregas completadas";

    public OrderNotDeliveredException() {
        super(ORDER_NOT_DELIVERED_MESSAGE);
    }

    public OrderNotDeliveredException(String message) {
        super(message);
    }
}
