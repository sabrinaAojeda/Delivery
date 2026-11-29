package org.jala.edu.delivery.application.usecase;

import java.util.UUID;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.RegisterCourierCommand;
import org.jala.edu.delivery.domain.courier.Courier;

public class RegisterCourierUseCase implements UseCase<RegisterCourierCommand, UUID> {

    private final CourierRepositoryPort courierRepository;

    public RegisterCourierUseCase(CourierRepositoryPort courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Override
    public UUID execute(RegisterCourierCommand command) {
        Courier newCourier = this.courierRepository.save(newModel(command));
        return newCourier.getId().value();
    }

    public Courier newModel(RegisterCourierCommand command) {
        if (courierRepository.existsByUserId(command.userId())) {
            throw new ConflictException("This user is already registered as a courier");
        }
        if (courierRepository.existsByIdentityNumber(command.identityNumber())) {
            throw new ConflictException("The identity number is already registered");
        }
        boolean hasPlate = command.licensePlate() != null && !command.licensePlate().isBlank();
        if (hasPlate && courierRepository.existsByLicensePlate(command.licensePlate())) {
            throw new ConflictException("The license plate is already registered");
        }
        return Courier.register(
                command.userId(),
                command.lastName(),
                command.firstName(),
                command.phone(),
                command.identityNumber(),
                command.vehicleType(),
                command.licensePlate());
    }
}
