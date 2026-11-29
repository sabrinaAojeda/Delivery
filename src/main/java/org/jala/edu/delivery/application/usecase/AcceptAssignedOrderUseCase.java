package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.NotFoundException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcceptAssignedOrderUseCase {

    private final DeliveryAssignmentRepositoryPort assignmentPort;
    private final CourierRepositoryPort courierPort;

    public AcceptAssignedOrderUseCase(
            DeliveryAssignmentRepositoryPort assignmentPort,
            CourierRepositoryPort courierPort) {
        this.assignmentPort = assignmentPort;
        this.courierPort = courierPort;
    }

    @Transactional
    public DeliveryAssignment execute(String orderId, String courierId) {
        DeliveryAssignment assignment = assignmentPort
                .findActiveByOrderIdWithLock(orderId)
                .orElseThrow(() -> new NotFoundException(
                        "No hay una asignación activa para este pedido."));

        if (!assignment.getCourierId().equals(courierId)) {
            throw new ConflictException(
                    "No tienes permiso para aceptar este pedido.");
        }
        if (assignment.getAcceptedAt() != null) {
            throw new ConflictException("El pedido ya fue aceptado por el repartidor asignado.");
        }

        DeliveryAssignment otherActiveAssignment = assignmentPort.findActiveByCourierId(courierId)
                .filter(activeAssignment -> !activeAssignment.getOrderId().equals(orderId))
                .orElse(null);
        if (otherActiveAssignment != null) {
            throw new ConflictException(
                    "No puedes aceptar el pedido mientras tienes otra entrega activa.");
        }

        Courier courier = courierPort.findById(CourierId.of(courierId))
                .orElseThrow(() -> new NotFoundException("No se encontró el repartidor asignado."));

        try {
            assignment.accept();
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }

        DeliveryAssignment savedAssignment = assignmentPort.save(assignment);
        courier.setAvailabilityStatus(AvailabilityStatus.BUSY);
        courierPort.save(courier);
        return savedAssignment;
    }
}
