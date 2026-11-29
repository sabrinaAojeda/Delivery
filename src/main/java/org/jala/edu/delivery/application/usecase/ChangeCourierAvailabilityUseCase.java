package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Alterna un repartidor entre AVAILABLE y OFFLINE. Un repartidor BUSY no puede cambiarse. */
@Service
public class ChangeCourierAvailabilityUseCase {

    private final CourierRepositoryPort courierRepository;

    public ChangeCourierAvailabilityUseCase(CourierRepositoryPort courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Transactional
    public Courier execute(String courierId, AvailabilityStatus target) {
        if (target != AvailabilityStatus.AVAILABLE && target != AvailabilityStatus.OFFLINE) {
            throw new ConflictException("Solo se puede cambiar a AVAILABLE u OFFLINE.");
        }
        Courier courier = courierRepository.findById(CourierId.of(courierId))
                .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));

        if (courier.getAvailabilityStatus() == AvailabilityStatus.BUSY) {
            throw new ConflictException("El repartidor tiene un pedido asignado y no puede cambiar de estado.");
        }
        if (target == AvailabilityStatus.AVAILABLE) {
            courier.goAvailable();
        } else {
            courier.goOffline();
        }
        return courierRepository.save(courier);
    }
}
