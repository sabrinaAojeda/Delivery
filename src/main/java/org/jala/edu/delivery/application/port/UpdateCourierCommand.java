package org.jala.edu.delivery.application.port;

import org.jala.edu.delivery.domain.courier.VehicleType;

public record UpdateCourierCommand(
        String courierId,
        String phone,
        VehicleType vehicleType,
        String licensePlate
) {
}
