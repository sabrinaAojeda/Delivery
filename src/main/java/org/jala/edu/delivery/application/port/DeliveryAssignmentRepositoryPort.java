package org.jala.edu.delivery.application.port;

import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import java.util.List;
import java.util.Optional;

public interface DeliveryAssignmentRepositoryPort {
    DeliveryAssignment save(DeliveryAssignment assignment);
    List<DeliveryAssignment> findAll();
    Optional<DeliveryAssignment> findByOrderId(String orderId);
    Optional<DeliveryAssignment> findActiveByCourierId(String courierId);
    Optional<DeliveryAssignment> findActiveByOrderId(String orderId);
    Optional<DeliveryAssignment> findActiveByOrderIdWithLock(String orderId);
}
