package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.UpdateCourierCommand;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateCourierUseCase {

    private final CourierRepositoryPort courierRepository;

    public UpdateCourierUseCase(CourierRepositoryPort courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Transactional
    public Courier execute(UpdateCourierCommand command) {
        if (command.phone() == null || command.phone().isBlank()) {
            throw new DomainException("El teléfono no puede quedar vacío");
        }

        Courier courier = courierRepository.findById(CourierId.of(command.courierId()))
                .orElseThrow(() -> new ConflictException("Repartidor no encontrado."));

        // Validar si la nueva patente ya está registrada por otro repartidor
        boolean hasPlate = command.licensePlate() != null && !command.licensePlate().isBlank();
        if (hasPlate && !command.licensePlate().equals(courier.getLicensePlate())
                && courierRepository.existsByLicensePlate(command.licensePlate())) {
            throw new ConflictException("La patente ya está registrada en otro vehículo.");
        }

        // Aplicar los cambios al dominio
        courier.updateProfile(
                command.phone(),
                command.vehicleType(),
                command.licensePlate()
        );

        return courierRepository.save(courier);
    }
}
// EOF
