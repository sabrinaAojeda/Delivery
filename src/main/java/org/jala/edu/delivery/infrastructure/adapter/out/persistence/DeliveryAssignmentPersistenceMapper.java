package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.DeliveryAssignmentJpaEntity;

import java.time.Instant;
import java.time.ZoneId;

public class DeliveryAssignmentPersistenceMapper {

    public static DeliveryAssignmentJpaEntity toEntity(DeliveryAssignment domain) {
        Instant assignedAt = toInstant(domain.getAssignedAt());
        Instant acceptedAt = toInstant(domain.getAcceptedAt());
        Instant pickedUpAt = toInstant(domain.getPickedUpAt());
        Instant completedAt = toInstant(domain.getCompletedAt());
        Instant rejectedAt = toInstant(domain.getRejectedAt());

        return new DeliveryAssignmentJpaEntity(
            domain.getId(),
            domain.getOrderId(),
            domain.getCourierId(),
            domain.getCurrentStatus(),
            assignedAt != null ? assignedAt : Instant.now(),
            acceptedAt,
            pickedUpAt,
            completedAt,
            domain.getRejectionReason(),
            rejectedAt,
            domain.getConfirmationCode(),
            domain.getFailedAttempts(),
            Instant.now(),
            Instant.now()
        );
    }

    public static DeliveryAssignment toDomain(DeliveryAssignmentJpaEntity entity) {
        DeliveryAssignment domain = new DeliveryAssignment(entity.getOrderId(), entity.getCourierId());
        domain.setId(entity.getId());
        domain.setCurrentStatus(entity.getCurrentStatus());
        domain.setAssignedAt(toLocalDateTime(entity.getAssignedAt()));
        domain.setAcceptedAt(toLocalDateTime(entity.getAcceptedAt()));
        domain.setPickedUpAt(toLocalDateTime(entity.getPickedUpAt()));
        domain.setCompletedAt(toLocalDateTime(entity.getCompletedAt()));
        domain.setRejectionReason(entity.getRejectionReason());
        domain.setRejectedAt(toLocalDateTime(entity.getRejectedAt()));
        domain.setConfirmationCode(entity.getConfirmationCode());
        domain.setFailedAttempts(entity.getFailedAttempts());
        return domain;
    }

    private static Instant toInstant(java.time.LocalDateTime value) {
        return value == null ? null : value.atZone(ZoneId.systemDefault()).toInstant();
    }

    private static java.time.LocalDateTime toLocalDateTime(Instant value) {
        return value == null ? null : java.time.LocalDateTime.ofInstant(value, ZoneId.systemDefault());
    }
}
