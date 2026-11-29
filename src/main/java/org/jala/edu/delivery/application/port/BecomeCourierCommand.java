package org.jala.edu.delivery.application.port;

import java.util.UUID;
import org.jala.edu.delivery.domain.courier.VehicleType;


public record BecomeCourierCommand(
        UUID userId,
        String currentRole,
        String firstName,
        String lastName,
        String phone,
        String identityNumber,
        VehicleType vehicleType,
        String licensePlate) {
}
