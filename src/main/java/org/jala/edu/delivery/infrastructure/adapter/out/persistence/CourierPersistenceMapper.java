package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import org.jala.edu.core.infrastructure.persistence.jpa.PersistenceMapper;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Component;

@Component
public class CourierPersistenceMapper implements PersistenceMapper<Courier, CourierId, CourierJpaEntity, String> {

    @Override
    public CourierJpaEntity toEntity(Courier courier) {
        return new CourierJpaEntity(
                toEntityId(courier.getId()),
                courier.getUserId(),
                courier.getFullName(),
                courier.getPhone(),
                courier.getIdentityNumber(),
                courier.getVehicleType(),
                courier.getLicensePlate(),
                courier.getAvailabilityStatus(),
                courier.isActive(),
                courier.getCreatedAt(),
                courier.getUpdatedAt());
    }

    @Override
    public Courier toDomain(CourierJpaEntity entity) {
        return Courier.restore(
                CourierId.of(entity.getId()),
                entity.getUserId(),
                entity.getFullName(),
                entity.getPhone(),
                entity.getIdentityNumber(),
                entity.getVehicleType(),
                entity.getLicensePlate(),
                entity.getAvailabilityStatus(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    @Override
    public String toEntityId(CourierId id) {
        return id.toString();
    }
}
