package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import java.util.Optional;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseEntityRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CourierJpaRepository extends BaseEntityRepository<CourierJpaEntity, String> {
    boolean existsByUserId(String userId);
    Optional<CourierJpaEntity> findByUserId(String userId);
    boolean existsByLicensePlate(String licensePlate);
    boolean existsByIdentityNumber(String identityNumber);
}
