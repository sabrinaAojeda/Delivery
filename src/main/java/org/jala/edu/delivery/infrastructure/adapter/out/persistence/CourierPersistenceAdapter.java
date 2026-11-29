package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import java.util.Optional;
import org.jala.edu.core.infrastructure.config.ConditionalOnJpaPersistence;
import org.jala.edu.core.infrastructure.persistence.jpa.JpaCrudRepositoryAdapter;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnJpaPersistence
public class CourierPersistenceAdapter extends JpaCrudRepositoryAdapter<Courier, CourierId, CourierJpaEntity, String>
        implements CourierRepositoryPort {

    private final CourierJpaRepository repository;
    private final CourierPersistenceMapper mapper;

    public CourierPersistenceAdapter(CourierJpaRepository repository, CourierPersistenceMapper mapper) {
        super(repository, mapper);
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean existsByUserId(String userId) {
        return repository.existsByUserId(userId);
    }

    @Override
    public Optional<Courier> findByUserId(String userId) {
        return repository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    public boolean existsByLicensePlate(String licensePlate) {
        return repository.existsByLicensePlate(licensePlate);
    }

    @Override
    public boolean existsByIdentityNumber(String identityNumber) {
        return repository.existsByIdentityNumber(identityNumber);
    }


}
