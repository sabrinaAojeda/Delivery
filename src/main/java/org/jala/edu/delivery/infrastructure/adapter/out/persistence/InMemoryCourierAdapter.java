package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import java.util.Optional;
import org.jala.edu.core.infrastructure.config.ConditionalOnInMemoryPersistence;
import org.jala.edu.core.infrastructure.persistence.memory.InMemoryCrudRepository;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnInMemoryPersistence
public class InMemoryCourierAdapter extends InMemoryCrudRepository<Courier, CourierId> implements CourierRepositoryPort {

    @Override
    public boolean existsByUserId(String userId) {
        return stream().anyMatch(c -> userId.equals(c.getUserId()));
    }

    @Override
    public Optional<Courier> findByUserId(String userId) {
        return stream().filter(c -> userId.equals(c.getUserId())).findFirst();
    }

    @Override
    public boolean existsByLicensePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.isBlank()) {
            return false;
        }
        return stream().anyMatch(c -> licensePlate.equals(c.getLicensePlate()));
    }

    @Override
    public boolean existsByIdentityNumber(String identityNumber) {
        if (identityNumber == null || identityNumber.isBlank()) {
            return false;
        }
        return stream().anyMatch(c -> identityNumber.equals(c.getIdentityNumber()));
    }
}
