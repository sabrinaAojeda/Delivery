package org.jala.edu.delivery.application.usecase;

import java.time.LocalDateTime;
import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class OrderAssignmentUseCase {

    private static final String ASSIGNED_STATUS = "ASSIGNED";
    private static final String CANCELLED_STATUS = "CANCELLED";

    private final CourierRepositoryPort courierPort;
    private final DeliveryAssignmentRepositoryPort assignmentPort;

    public OrderAssignmentUseCase(
            CourierRepositoryPort courierPort,
            DeliveryAssignmentRepositoryPort assignmentPort) {
        this.courierPort = courierPort;
        this.assignmentPort = assignmentPort;
    }

    public Optional<DeliveryAssignment> execute(String orderId) {
        String requestedOrderId = requireOrderId(orderId);
        if (assignmentPort.findActiveByOrderId(requestedOrderId).isPresent()) {
            throw new ConflictException("El pedido ya tiene una asignación activa.");
        }

        Optional<DeliveryAssignment> previousAssignment = assignmentPort.findByOrderId(requestedOrderId);
        if (previousAssignment.isPresent()
                && !CANCELLED_STATUS.equals(previousAssignment.orElseThrow().getCurrentStatus())) {
            throw new ConflictException("El pedido ya tiene una asignación o finalizó.");
        }

        String previousCourierId = previousAssignment.map(DeliveryAssignment::getCourierId).orElse(null);
        Optional<Courier> selectedCourier = findEligibleCourier(previousCourierId);
        if (selectedCourier.isEmpty()) {
            return Optional.empty();
        }

        String courierId = selectedCourier.orElseThrow().getId().toString();
        DeliveryAssignment assignment = previousAssignment
                .map(existing -> prepareReassignment(existing, courierId))
                .orElseGet(() -> new DeliveryAssignment(requestedOrderId, courierId));

        try {
            return Optional.of(assignmentPort.save(assignment));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("El pedido o el repartidor ya tiene una asignación activa.");
        }
    }

    private Optional<Courier> findEligibleCourier(String excludedCourierId) {
        return courierPort.findAll().stream()
                .filter(Courier::isActive)
                .filter(courier -> courier.getAvailabilityStatus() == AvailabilityStatus.AVAILABLE)
                .filter(courier -> !courier.getId().toString().equals(excludedCourierId))
                .filter(courier -> assignmentPort.findActiveByCourierId(courier.getId().toString()).isEmpty())
                .findFirst();
    }

    private DeliveryAssignment prepareReassignment(DeliveryAssignment assignment, String courierId) {
        assignment.setCourierId(courierId);
        assignment.setCurrentStatus(ASSIGNED_STATUS);
        assignment.setAssignedAt(LocalDateTime.now());
        assignment.setAcceptedAt(null);
        assignment.setPickedUpAt(null);
        assignment.setCompletedAt(null);
        assignment.setRejectionReason(null);
        assignment.setRejectedAt(null);
        return assignment;
    }

    private String requireOrderId(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new ConflictException("El identificador del pedido es obligatorio.");
        }
        return orderId.strip();
    }
}
