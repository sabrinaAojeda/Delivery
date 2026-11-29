package org.jala.edu.delivery.application.usecase;

import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAssignedNotification;
import org.springframework.stereotype.Service;

@Service
public class GetPendingOrderNotificationUseCase {

    private final DeliveryAssignmentRepositoryPort assignmentPort;

    public GetPendingOrderNotificationUseCase(DeliveryAssignmentRepositoryPort assignmentPort) {
        this.assignmentPort = assignmentPort;
    }

    public Optional<OrderAssignedNotification> execute(String courierId) {
        if (courierId == null || courierId.isBlank()) {
            throw new ConflictException("El identificador del repartidor es obligatorio.");
        }

        String requestedCourierId = courierId.strip();
        return assignmentPort.findActiveByCourierId(requestedCourierId)
                .filter(assignment -> requestedCourierId.equals(assignment.getCourierId()))
                .filter(this::isPendingResponse)
                .map(assignment -> new OrderAssignedNotification(
                        assignment.getOrderId(),
                        assignment.getCourierId(),
                        assignment.getAssignedAt()
                ));
    }

    private boolean isPendingResponse(DeliveryAssignment assignment) {
        return "ASSIGNED".equals(assignment.getCurrentStatus()) && assignment.getAcceptedAt() == null;
    }
}
