package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AcceptOrderUseCase {

  private final CourierRepositoryPort courierPort;
  private final DeliveryAssignmentRepositoryPort assignmentPort;

  public AcceptOrderUseCase(CourierRepositoryPort courierPort, DeliveryAssignmentRepositoryPort assignmentPort) {
    this.courierPort = courierPort;
    this.assignmentPort = assignmentPort;
  }

  @Transactional
  public DeliveryAssignment execute(String orderId, String courierId) {
    Courier courier = courierPort.findById(CourierId.of(courierId))
        .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));

    if (courier.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE) {
      throw new ConflictException("El repartidor no est\u00e1 disponible.");
    }

    Optional<DeliveryAssignment> existing = assignmentPort.findByOrderId(orderId);
    DeliveryAssignment assignment;

    if (existing.isPresent()) {
      assignment = existing.get();
      String status = assignment.getCurrentStatus();

      if ("DELIVERED".equals(status)) {
        throw new ConflictException("El pedido " + orderId + " ya fue entregado y finaliz\u00f3.");
      } else if ("PICKED_UP".equals(status) || "IN_TRANSIT".equals(status)) {
        throw new ConflictException("El pedido " + orderId + " ya est\u00e1 en camino.");
      } else if ("ASSIGNED".equals(status)) {
        throw new ConflictException("El pedido " + orderId + " ya fue asignado a otro repartidor.");
      }

      assignment.setCourierId(courierId);
      assignment.setAssignedAt(LocalDateTime.now());
      assignment.setAcceptedAt(null);
      assignment.setRejectedAt(null);
      assignment.setRejectionReason(null);
      assignment.setCurrentStatus("ASSIGNED");
    } else {
      assignment = new DeliveryAssignment(orderId, courierId);
    }

    assignment.accept();

    try {
      DeliveryAssignment saved = assignmentPort.save(assignment);

      courier.setAvailabilityStatus(AvailabilityStatus.BUSY);
      courierPort.save(courier);

      return saved;
    } catch (DataIntegrityViolationException e) {
      throw new ConflictException("El pedido ya fue tomado o el repartidor tiene un viaje activo.");
    }
  }

  public List<DeliveryAssignment> getAllAssignments() {
    return assignmentPort.findAll();
  }

  public List<Courier> getAllCouriers() {
    return courierPort.findAll();
  }
}
