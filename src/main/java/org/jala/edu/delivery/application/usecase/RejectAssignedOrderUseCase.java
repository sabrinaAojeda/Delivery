package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.application.port.out.DeliveryRejectionRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.DeliveryRejection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RejectAssignedOrderUseCase {

    private static final int MAX_REASON_LENGTH = 255;

    private final DeliveryAssignmentRepositoryPort assignmentPort;
    private final CourierRepositoryPort courierPort;
    private final DeliveryRejectionRepositoryPort rejectionPort;

    public RejectAssignedOrderUseCase(DeliveryAssignmentRepositoryPort assignmentPort,
                                      CourierRepositoryPort courierPort,
                                      DeliveryRejectionRepositoryPort rejectionPort) {
        this.assignmentPort = assignmentPort;
        this.courierPort = courierPort;
        this.rejectionPort = rejectionPort;
    }

    @Transactional
    public DeliveryAssignment execute(String orderId, String courierId, String reason) {
        String normalizedOrderId = requireText(orderId, "El identificador del pedido es obligatorio.");
        String normalizedCourierId = requireText(courierId, "El identificador del repartidor es obligatorio.");
        String normalizedReason = normalizeReason(reason);

        DeliveryAssignment assignment = assignmentPort.findActiveByOrderIdWithLock(normalizedOrderId)
                .orElseThrow(() -> new ConflictException("El pedido ya no está disponible para rechazar."));
        if (!normalizedCourierId.equals(assignment.getCourierId())) {
            throw new ConflictException("Solo el repartidor destinatario puede rechazar el pedido.");
        }
        if (assignment.getAcceptedAt() != null) {
            throw new ConflictException("El pedido ya fue aceptado y no puede rechazarse.");
        }

        Courier courier = findCourier(normalizedCourierId);
        try {
            assignment.reject(normalizedReason);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ConflictException(exception.getMessage());
        }

        DeliveryAssignment savedAssignment = assignmentPort.save(assignment);
        rejectionPort.save(DeliveryRejection.from(savedAssignment));
        courier.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        courierPort.save(courier);
        return savedAssignment;
    }

    private Courier findCourier(String courierId) {
        try {
            return courierPort.findById(CourierId.of(courierId))
                    .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));
        } catch (IllegalArgumentException exception) {
            throw new ConflictException("El identificador del repartidor no es válido.");
        }
    }

    private String normalizeReason(String reason) {
        String normalizedReason = requireText(reason, "El motivo del rechazo es obligatorio.");
        if (normalizedReason.length() > MAX_REASON_LENGTH) {
            throw new ConflictException("El motivo del rechazo no puede superar 255 caracteres.");
        }
        return normalizedReason;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ConflictException(message);
        }
        return value.strip();
    }
}
