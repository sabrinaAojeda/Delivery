package org.jala.edu.delivery.application.port;

import org.jala.edu.delivery.domain.courier.VehicleType;

public record RegisterCourierCommand(
        String userId,
        String lastName,
        String firstName,
        String phone,
        String identityNumber,
        VehicleType vehicleType,
        String licensePlate) {

    //Nombre para mostrar: "Nombre Apellido
    public String fullName() {
        return (firstName == null ? "" : firstName.strip()) + " " + (lastName == null ? "" : lastName.strip());
    }
}
