package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RejectOrderUseCase {

  private final DeliveryAssignmentRepositoryPort assignmentPort;
  private final CourierRepositoryPort courierPort;

  public RejectOrderUseCase(DeliveryAssignmentRepositoryPort assignmentPort, CourierRepositoryPort courierPort) {
    this.assignmentPort = assignmentPort;
    this.courierPort = courierPort;
  }

  @Transactional
  public DeliveryAssignment execute(String courierId, String reason) {
    DeliveryAssignment assignment = assignmentPort.findActiveByCourierId(courierId)
        .orElseThrow(() -> new ConflictException("No tienes un pedido activo para rechazar."));

    try {
      assignment.reject(reason);
    } catch (IllegalArgumentException | IllegalStateException e) {
      throw new ConflictException(e.getMessage());
    }

    DeliveryAssignment saved = assignmentPort.save(assignment);

    Courier courier = courierPort.findById(CourierId.of(courierId))
        .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));
    courier.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
    courierPort.save(courier);

    return saved;
  }
}
