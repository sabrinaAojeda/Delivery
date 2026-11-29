package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarkAsPickedUpUseCase {

  private final DeliveryAssignmentRepositoryPort assignmentPort;

  public MarkAsPickedUpUseCase(DeliveryAssignmentRepositoryPort assignmentPort) {
    this.assignmentPort = assignmentPort;
  }

  @Transactional
  public DeliveryAssignment execute(String assignmentId) {
    DeliveryAssignment assignment = assignmentPort.findActiveByCourierId(assignmentId) // Buscamos por ID real del repartidor
        .orElseThrow(() -> new ConflictException("No tienes un viaje activo para retirar."));

    if (!"ASSIGNED".equals(assignment.getCurrentStatus())) {
      throw new ConflictException("El pedido no está ASIGNADO, no puedes retirarlo.");
    }

    assignment.markAsPickedUp();
    return assignmentPort.save(assignment);
  }
}
