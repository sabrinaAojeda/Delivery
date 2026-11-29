package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import org.jala.edu.core.infrastructure.config.ConditionalOnJpaPersistence;
import org.jala.edu.delivery.application.port.out.DeliveryRejectionRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryRejection;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnJpaPersistence
public class JpaDeliveryRejectionRepositoryAdapter implements DeliveryRejectionRepositoryPort {

    private final DeliveryRejectionJpaRepository repository;

    public JpaDeliveryRejectionRepositoryAdapter(DeliveryRejectionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public DeliveryRejection save(DeliveryRejection rejection) {
        DeliveryRejectionJpaEntity entity = new DeliveryRejectionJpaEntity(
                rejection.id(),
                rejection.assignmentId(),
                rejection.orderId(),
                rejection.courierId(),
                rejection.reason(),
                rejection.rejectedAt()
        );
        DeliveryRejectionJpaEntity saved = repository.save(entity);
        return new DeliveryRejection(
                saved.getId(),
                saved.getAssignmentId(),
                saved.getOrderId(),
                saved.getCourierId(),
                saved.getReason(),
                saved.getRejectedAt()
        );
    }
}
