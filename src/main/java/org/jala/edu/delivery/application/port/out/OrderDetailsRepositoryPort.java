package org.jala.edu.delivery.application.port.out;

import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import java.util.Optional;

public interface OrderDetailsRepositoryPort {
    Optional<OrderAddressDetails> findAddressDetailsByOrderId(String orderId);
}
