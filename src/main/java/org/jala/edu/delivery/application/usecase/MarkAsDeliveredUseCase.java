package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.DeliveryAssignmentJpaRepository;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.CourierCommissionJpaEntity;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.CourierCommissionJpaRepository;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.DeliveryAssignmentJpaEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class MarkAsDeliveredUseCase {

  private final DeliveryAssignmentRepositoryPort assignmentPort;
  private final CourierRepositoryPort courierPort;
  private final DeliveryAssignmentJpaRepository assignmentJpaRepo;
  private final CourierCommissionJpaRepository commissionRepo;

  public MarkAsDeliveredUseCase(DeliveryAssignmentRepositoryPort assignmentPort,
      CourierRepositoryPort courierPort,
      DeliveryAssignmentJpaRepository assignmentJpaRepo,
      CourierCommissionJpaRepository commissionRepo) {
    this.assignmentPort = assignmentPort;
    this.courierPort = courierPort;
    this.assignmentJpaRepo = assignmentJpaRepo;
    this.commissionRepo = commissionRepo;
  }

  @Transactional
  public DeliveryAssignment execute(String courierId, String code) {
    DeliveryAssignment assignment = assignmentPort.findActiveByCourierId(courierId)
        .orElseThrow(() -> new ConflictException("No tienes un viaje activo para entregar."));

    if (!"PICKED_UP".equals(assignment.getCurrentStatus())) {
      throw new ConflictException("El pedido no est\u00e1 EN CAMINO, no puedes entregarlo.");
    }

    try {
      assignment.validateCode(code);
    } catch (IllegalArgumentException | IllegalStateException e) {
      assignmentPort.save(assignment);
      throw new ConflictException(e.getMessage());
    }

    assignment.markAsDelivered();
    DeliveryAssignment saved = assignmentPort.save(assignment);

    Courier courier = courierPort.findById(CourierId.of(courierId))
        .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));

    courier.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
    courierPort.save(courier);

    crearComision(saved.getId(), courierId);

    return saved;
  }

  private void crearComision(String assignmentId, String courierId) {
    DeliveryAssignmentJpaEntity assignmentEntity = assignmentJpaRepo.findById(assignmentId)
        .orElseThrow(() -> new ConflictException("Error interno: Asignaci\u00f3n JPA no encontrada."));

    BigDecimal comisionCalculada = new BigDecimal("2500.00");

    CourierCommissionJpaEntity commission = new CourierCommissionJpaEntity(
        UUID.randomUUID().toString(),
        assignmentEntity,
        courierId,
        comisionCalculada,
        "PENDING",
        null,
        Instant.now(),
        Instant.now()
    );
    commissionRepo.save(commission);
  }
}
