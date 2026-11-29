package org.jala.edu.delivery.domain.courier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.jala.edu.core.domain.exception.DomainException;
import org.junit.jupiter.api.Test;


class CourierTest {

    private Courier newCourier() {
        return Courier.register("user-1", "Lopez", "Ana", "1155551234", "12345678",
                VehicleType.MOTORCYCLE, "ABC123");
    }

    private Courier restored(AvailabilityStatus status, boolean active) {
        return Courier.restore(CourierId.newId(), "user-1", "Ana Lopez", "1155551234", "12345678",
                VehicleType.MOTORCYCLE, "ABC123", status, active, Instant.now(), Instant.now());
    }

    // ---------- register ----------

    @Test
    void should_startOfflineAndActive_when_registered() {
        Courier courier = newCourier();

        assertEquals(AvailabilityStatus.OFFLINE, courier.getAvailabilityStatus());
        assertTrue(courier.isActive());
        assertNotNull(courier.getId());
    }

    @Test
    void should_buildFullNameAsFirstNameThenLastName_when_registered() {
        Courier courier = Courier.register("user-1", "  Lopez ", " Ana  ", "1155551234", "12345678",
                VehicleType.BICYCLE, null);

        assertEquals("Ana Lopez", courier.getFullName());
    }

    @Test
    void should_reject_when_registeredWithInvalidPhone() {
        DomainException ex = assertThrows(DomainException.class, () -> Courier.register(
                "user-1", "Lopez", "Ana", "abc", "12345678", VehicleType.BICYCLE, null));

        assertEquals(CourierValidator.PHONE_FORMAT_MESSAGE, ex.getMessage());
    }

    @Test
    void should_reject_when_registeredMotorcycleWithoutPlate() {
        DomainException ex = assertThrows(DomainException.class, () -> Courier.register(
                "user-1", "Lopez", "Ana", "1155551234", "12345678", VehicleType.MOTORCYCLE, null));

        assertEquals(CourierValidator.PLATE_REQUIRED_MESSAGE, ex.getMessage());
    }

    // ---------- goAvailable / goOffline ----------

    @Test
    void should_becomeAvailable_when_offlineAndActive() {
        Courier courier = restored(AvailabilityStatus.OFFLINE, true);

        courier.goAvailable();

        assertEquals(AvailabilityStatus.AVAILABLE, courier.getAvailabilityStatus());
    }

    @Test
    void should_becomeOffline_when_available() {
        Courier courier = restored(AvailabilityStatus.AVAILABLE, true);

        courier.goOffline();

        assertEquals(AvailabilityStatus.OFFLINE, courier.getAvailabilityStatus());
    }

    @Test
    void should_notGoAvailable_when_busy() {
        Courier courier = restored(AvailabilityStatus.BUSY, true);

        DomainException ex = assertThrows(DomainException.class, courier::goAvailable);

        assertEquals("No se puede cambiar el estado: el repartidor tiene un pedido asignado", ex.getMessage());
        assertEquals(AvailabilityStatus.BUSY, courier.getAvailabilityStatus());
    }

    @Test
    void should_notGoOffline_when_busy() {
        Courier courier = restored(AvailabilityStatus.BUSY, true);

        assertThrows(DomainException.class, courier::goOffline);

        assertEquals(AvailabilityStatus.BUSY, courier.getAvailabilityStatus());
    }

    @Test
    void should_notGoAvailable_when_deactivated() {
        Courier courier = restored(AvailabilityStatus.OFFLINE, false);

        DomainException ex = assertThrows(DomainException.class, courier::goAvailable);

        assertEquals("El repartidor está dado de baja", ex.getMessage());
    }

    // ---------- deactivate ----------

    @Test
    void should_beInactiveAndOffline_when_deactivatedWhileAvailable() {
        Courier courier = restored(AvailabilityStatus.AVAILABLE, true);

        courier.deactivate();

        assertFalse(courier.isActive());
        assertEquals(AvailabilityStatus.OFFLINE, courier.getAvailabilityStatus());
    }

    @Test
    void should_notDeactivate_when_busy() {
        Courier courier = restored(AvailabilityStatus.BUSY, true);

        assertThrows(DomainException.class, courier::deactivate);

        assertTrue(courier.isActive());
        assertEquals(AvailabilityStatus.BUSY, courier.getAvailabilityStatus());
    }

    // ---------- updateProfile ----------

    @Test
    void should_updatePhoneAndVehicle_when_dataIsValid() {
        Courier courier = newCourier();

        courier.updateProfile("1166667777", VehicleType.CAR, "XYZ789");

        assertEquals("1166667777", courier.getPhone());
        assertEquals(VehicleType.CAR, courier.getVehicleType());
        assertEquals("XYZ789", courier.getLicensePlate());
    }

    @Test
    void should_keepNameAndIdentity_when_profileIsUpdated() {
        Courier courier = newCourier();

        courier.updateProfile("1166667777", VehicleType.CAR, "XYZ789");

        assertEquals("Ana Lopez", courier.getFullName());
        assertEquals("12345678", courier.getIdentityNumber());
    }

    @Test
    void should_dropPlate_when_changedToBicycleWithoutPlate() {
        Courier courier = newCourier();

        courier.updateProfile("1166667777", VehicleType.BICYCLE, null);

        assertEquals(VehicleType.BICYCLE, courier.getVehicleType());
        assertNull(courier.getLicensePlate());
    }

    @Test
    void should_reject_when_updatedWithInvalidPhone() {
        Courier courier = newCourier();

        DomainException ex = assertThrows(DomainException.class,
                () -> courier.updateProfile("12", VehicleType.MOTORCYCLE, "ABC123"));

        assertEquals(CourierValidator.PHONE_LENGTH_MESSAGE, ex.getMessage());
        assertEquals("1155551234", courier.getPhone());
    }

    @Test
    void should_reject_when_bicycleKeepsPlate() {
        Courier courier = newCourier();

        DomainException ex = assertThrows(DomainException.class,
                () -> courier.updateProfile("1166667777", VehicleType.BICYCLE, "ABC123"));

        assertEquals("Una bicicleta no puede tener patente.", ex.getMessage());
    }

    @Test
    void should_reject_when_carHasInvalidPlate() {
        Courier courier = newCourier();

        DomainException ex = assertThrows(DomainException.class,
                () -> courier.updateProfile("1166667777", VehicleType.CAR, "AB-12"));

        assertEquals(CourierValidator.PLATE_FORMAT_MESSAGE, ex.getMessage());
    }
}
