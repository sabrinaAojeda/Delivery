package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Da de baja (baja lógica) a un repartidor. Se conserva su historial de entregas y comisiones. */
@Service
public class DeactivateCourierUseCase {

    private final CourierRepositoryPort courierRepository;

    public DeactivateCourierUseCase(CourierRepositoryPort courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Transactional
    public Courier execute(String courierId) {
        Courier courier = courierRepository.findById(CourierId.of(courierId))
                .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));

        if (courier.getAvailabilityStatus() == AvailabilityStatus.BUSY) {
            throw new ConflictException("El repartidor tiene un pedido asignado y no se puede dar de baja.");
        }
        courier.deactivate();
        return courierRepository.save(courier);
    }
}
