package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import org.jala.edu.delivery.application.port.out.OrderDetailsRepositoryPort;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;

import java.util.Map;
import java.util.Optional;

import static org.jala.edu.delivery.TestData.*;

public class InMemoryOrderDetailsAdapter implements OrderDetailsRepositoryPort {

    private final Map<String, OrderAddressDetails> db = Map.of(
            ORDER_1, new OrderAddressDetails(ORDER_1, ADDRESS_MERCHANT_1, ADDRESS_CUSTOMER_1),
            ORDER_2, new OrderAddressDetails(ORDER_2, null, ADDRESS_CUSTOMER_2),
            ORDER_3, new OrderAddressDetails(ORDER_3, ADDRESS_MERCHANT_3, null),
            ORDER_4, new OrderAddressDetails(ORDER_4, null, null)
    );

    @Override
    public Optional<OrderAddressDetails> findAddressDetailsByOrderId(String orderId) {
        return Optional.ofNullable(db.get(orderId));
    }
}
