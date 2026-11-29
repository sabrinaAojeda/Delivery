package org.jala.edu.delivery.domain.courier;

import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.ToString;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.core.domain.model.BaseModel;

@Getter
@ToString(callSuper = true)
public class Courier extends BaseModel<CourierId> {

    private final String userId;
    private String fullName;
    private String phone;
    private final String identityNumber;
    private VehicleType vehicleType;
    private String licensePlate;
    private AvailabilityStatus availabilityStatus;
    private boolean active;

    private Courier(CourierId id, String userId, String fullName, String phone, String identityNumber,
                    VehicleType vehicleType, String licensePlate, AvailabilityStatus availabilityStatus,
                    boolean active, Instant createdAt, Instant updatedAt) {
        super(id, createdAt, updatedAt);
        this.userId = requireText(userId, "User ID");
        this.fullName = fullName;
        this.phone = phone;
        this.identityNumber = identityNumber;
        this.vehicleType = Objects.requireNonNull(vehicleType, "Vehicle type is required");
        this.licensePlate = licensePlate;
        this.availabilityStatus = Objects.requireNonNull(availabilityStatus, "Availability status is required");
        this.active = active;
        validateVehicleRules(vehicleType, licensePlate);
    }

    public static Courier register(String userId, String lastName, String firstName, String phone,
                                   String identityNumber, VehicleType vehicleType, String licensePlate) {
        CourierValidator.validateLastName(lastName);
        CourierValidator.validateFirstName(firstName);
        CourierValidator.validatePhone(phone);
        CourierValidator.validateIdentityNumber(identityNumber);
        Objects.requireNonNull(vehicleType, "Vehicle type is required");
        if (vehicleType.requiresLicensePlate()) {
            CourierValidator.validateLicensePlate(licensePlate);
        }

        // Se persiste como un único nombre para mostrar: "Nombre Apellido"
        String fullName = firstName.strip() + " " + lastName.strip();
        return new Courier(CourierId.newId(), userId, fullName, phone, identityNumber,
                vehicleType, licensePlate, AvailabilityStatus.OFFLINE, true, now(), now());
    }

    public static Courier restore(CourierId id, String userId, String fullName, String phone,
                                  String identityNumber, VehicleType vehicleType, String licensePlate,
                                  AvailabilityStatus availabilityStatus, boolean active,
                                  Instant createdAt, Instant updatedAt) {
        return new Courier(id, userId, fullName, phone, identityNumber, vehicleType,
                licensePlate, availabilityStatus, active, createdAt, updatedAt);
    }

    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) {
        this.availabilityStatus = Objects.requireNonNull(availabilityStatus, "Availability status is required");
    }

    // Baja lógica: el repartidor deja de listarse y queda OFFLINE-Forever. No se puede dar de baja con un pedido asignado.
    public void deactivate() {
        ensureNotBusy();
        this.availabilityStatus = AvailabilityStatus.OFFLINE;
        this.active = false;
    }

    public void goAvailable() {
        ensureNotBusy();
        ensureActive();
        this.availabilityStatus = AvailabilityStatus.AVAILABLE;
    }

    public void goOffline() {
        ensureNotBusy();
        this.availabilityStatus = AvailabilityStatus.OFFLINE;
    }

    private void ensureActive() {
        if (!active) {
            throw new DomainException("El repartidor está dado de baja");
        }
    }

    private void ensureNotBusy() {
        if (availabilityStatus == AvailabilityStatus.BUSY) {
            throw new DomainException("No se puede cambiar el estado: el repartidor tiene un pedido asignado");
        }
    }

    public void updateProfile(String phone, VehicleType vehicleType, String licensePlate) {
        CourierValidator.validatePhone(phone);
        Objects.requireNonNull(vehicleType, "Vehicle type is required");
        validateVehicleRules(vehicleType, licensePlate);
        if (vehicleType.requiresLicensePlate()) {
            CourierValidator.validateLicensePlate(licensePlate);
        }

        this.phone = requireText(phone, "Phone");
        this.vehicleType = vehicleType;
        this.licensePlate = licensePlate;
    }

    private static void validateVehicleRules(VehicleType vehicleType, String licensePlate) {
        boolean hasPlate = licensePlate != null && !licensePlate.isBlank();
        if (!vehicleType.requiresLicensePlate() && hasPlate) {
            throw new DomainException(CourierValidator.noPlateMessage(vehicleType));
        }
        if (vehicleType.requiresLicensePlate() && !hasPlate) {
            throw new DomainException("The license plate is required for a motorcycle or a car");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(field + " cannot be blank");
        }
        return value.strip();
    }

}
