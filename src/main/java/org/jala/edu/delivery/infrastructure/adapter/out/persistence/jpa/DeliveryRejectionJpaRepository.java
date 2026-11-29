package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRejectionJpaRepository extends JpaRepository<DeliveryRejectionJpaEntity, String> {
}
