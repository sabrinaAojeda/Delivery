package org.jala.edu.delivery.application.usecase;

import java.util.UUID;
import org.jala.edu.core.application.port.out.UserRoleChangePort;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.delivery.application.port.BecomeCourierCommand;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.RegisterCourierCommand;
import org.jala.edu.delivery.domain.courier.Courier;

/**
 * Turns an existing customer account into a courier: creates the {@link Courier} linked to the user
 * and switches the user's role to {@code COURIER}. If the role change fails, the courier is removed
 * so the two stay consistent.
 */
public class BecomeCourierUseCase implements UseCase<BecomeCourierCommand, UUID> {

    static final String CUSTOMER_ROLE = "CUSTOMER";
    static final String COURIER_ROLE = "COURIER";

    private final RegisterCourierUseCase registerCourier;
    private final CourierRepositoryPort courierRepository;
    private final UserRoleChangePort userRoleChange;

    public BecomeCourierUseCase(RegisterCourierUseCase registerCourier, CourierRepositoryPort courierRepository,
                                UserRoleChangePort userRoleChange) {
        this.registerCourier = registerCourier;
        this.courierRepository = courierRepository;
        this.userRoleChange = userRoleChange;
    }

    @Override
    public UUID execute(BecomeCourierCommand command) {
        if (!CUSTOMER_ROLE.equals(command.currentRole())) {
            throw new DomainException("Solo los clientes pueden registrarse como repartidor.");
        }

        // Validates the data and checks that the user, identity number and plate are not already registered.
        Courier courier = registerCourier.newModel(new RegisterCourierCommand(
                command.userId().toString(),
                command.lastName(),
                command.firstName(),
                command.phone(),
                command.identityNumber(),
                command.vehicleType(),
                command.licensePlate()));
        Courier saved = courierRepository.save(courier);

        try {
            userRoleChange.changeRole(command.userId(), COURIER_ROLE);
        } catch (RuntimeException e) {
            courierRepository.deleteById(saved.getId());
            throw e;
        }
        return saved.getId().value();
    }
}
