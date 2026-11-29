package org.jala.edu.delivery.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record DeliveryRejection(
        String id,
        String assignmentId,
        String orderId,
        String courierId,
        String reason,
        LocalDateTime rejectedAt
) {

    public DeliveryRejection(String assignmentId, String orderId, String courierId,
                             String reason, LocalDateTime rejectedAt) {
        this(UUID.randomUUID().toString(), assignmentId, orderId, courierId, reason, rejectedAt);
    }

    public static DeliveryRejection from(DeliveryAssignment assignment) {
        return new DeliveryRejection(
                assignment.getId(),
                assignment.getOrderId(),
                assignment.getCourierId(),
                assignment.getRejectionReason(),
                assignment.getRejectedAt()
        );
    }
}
