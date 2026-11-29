package org.jala.edu.delivery.application.port.out;

import org.jala.edu.delivery.domain.model.DeliveryRejection;

public interface DeliveryRejectionRepositoryPort {

    DeliveryRejection save(DeliveryRejection rejection);
}
