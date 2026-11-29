package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.DeliveryAssignmentJpaEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class DeliveryAssignmentPersistenceAdapter
        implements DeliveryAssignmentRepositoryPort {

    private final DeliveryAssignmentJpaRepository repository;

    public DeliveryAssignmentPersistenceAdapter(
            DeliveryAssignmentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public DeliveryAssignment save(DeliveryAssignment assignment) {
        DeliveryAssignmentJpaEntity saved = repository.save(
                DeliveryAssignmentPersistenceMapper.toEntity(assignment));
        return DeliveryAssignmentPersistenceMapper.toDomain(saved);
    }

    @Override
    public List<DeliveryAssignment> findAll() {
        return repository.findAll().stream()
                .map(DeliveryAssignmentPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<DeliveryAssignment> findByOrderId(String orderId) {
        return repository.findFirstByOrderIdOrderByAssignedAtDesc(orderId)
                .map(DeliveryAssignmentPersistenceMapper::toDomain);
    }

    @Override
    public Optional<DeliveryAssignment> findActiveByCourierId(String courierId) {
        return repository.findActiveByCourierId(courierId)
                .map(DeliveryAssignmentPersistenceMapper::toDomain);
    }


    @Override
    public Optional<DeliveryAssignment> findActiveByOrderId(String orderId) {
        return repository.findActiveByOrderId(orderId)
                .map(DeliveryAssignmentPersistenceMapper::toDomain);
    }

    @Override
    public Optional<DeliveryAssignment> findActiveByOrderIdWithLock(String orderId) {
        return repository.findActiveByOrderIdWithLock(orderId)
                .map(DeliveryAssignmentPersistenceMapper::toDomain);
    }
}
