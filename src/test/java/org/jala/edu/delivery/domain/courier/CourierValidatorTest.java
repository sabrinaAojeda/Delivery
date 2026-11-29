package org.jala.edu.delivery.domain.courier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.jala.edu.core.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

/** Reglas de validación de los campos del repartidor (registro y edición). */
class CourierValidatorTest {

    private static String messageOf(Runnable action) {
        return assertThrows(DomainException.class, action::run).getMessage();
    }

    // ---------- Nombre y apellido ----------

    @Test
    void should_accept_when_nameHasAccentsAndSeparators() {
        assertDoesNotThrow(() -> CourierValidator.validateFirstName("María José"));
        assertDoesNotThrow(() -> CourierValidator.validateLastName("O'Connor-Núñez"));
    }

    @Test
    void should_reject_when_firstNameIsBlank() {
        assertEquals("Campo \"Nombre\": es obligatorio", messageOf(() -> CourierValidator.validateFirstName("  ")));
    }

    @Test
    void should_reject_when_lastNameIsNull() {
        assertEquals("Campo \"Apellido\": es obligatorio", messageOf(() -> CourierValidator.validateLastName(null)));
    }

    @Test
    void should_reject_when_nameIsTooShort() {
        assertEquals("Campo \"Nombre\": mínimo 2 caracteres", messageOf(() -> CourierValidator.validateFirstName("A")));
    }

    @Test
    void should_reject_when_nameIsTooLong() {
        String longName = "a".repeat(CourierValidator.NAME_MAX + 1);
        assertEquals("Campo \"Apellido\": máximo 50 caracteres", messageOf(() -> CourierValidator.validateLastName(longName)));
    }

    @Test
    void should_reject_when_nameHasDigitsOrSymbols() {
        assertEquals("Campo \"Nombre\": solo puede contener letras", messageOf(() -> CourierValidator.validateFirstName("Ana1")));
        assertEquals("Campo \"Apellido\": solo puede contener letras", messageOf(() -> CourierValidator.validateLastName("Lo@pez")));
    }

    // ---------- Teléfono ----------

    @Test
    void should_accept_when_phoneIsNumericAndInRange() {
        assertDoesNotThrow(() -> CourierValidator.validatePhone("1155551234"));
        assertDoesNotThrow(() -> CourierValidator.validatePhone("1".repeat(CourierValidator.PHONE_MIN)));
        assertDoesNotThrow(() -> CourierValidator.validatePhone("1".repeat(CourierValidator.PHONE_MAX)));
    }

    @Test
    void should_reject_when_phoneIsBlank() {
        assertEquals("El teléfono es obligatorio.", messageOf(() -> CourierValidator.validatePhone(" ")));
        assertEquals("El teléfono es obligatorio.", messageOf(() -> CourierValidator.validatePhone(null)));
    }

    @Test
    void should_reject_when_phoneHasNonDigits() {
        assertEquals(CourierValidator.PHONE_FORMAT_MESSAGE, messageOf(() -> CourierValidator.validatePhone("11-5555-1234")));
        assertEquals(CourierValidator.PHONE_FORMAT_MESSAGE, messageOf(() -> CourierValidator.validatePhone("1155551234 ")));
    }

    @Test
    void should_reject_when_phoneLengthIsOutOfRange() {
        assertEquals(CourierValidator.PHONE_LENGTH_MESSAGE, messageOf(() -> CourierValidator.validatePhone("123456")));
        assertEquals(CourierValidator.PHONE_LENGTH_MESSAGE, messageOf(() -> CourierValidator.validatePhone("1".repeat(16))));
    }

    // ---------- Número de identidad ----------

    @Test
    void should_accept_when_identityIsNumericAndInRange() {
        assertDoesNotThrow(() -> CourierValidator.validateIdentityNumber("12345678"));
    }

    @Test
    void should_reject_when_identityIsBlank() {
        assertEquals("Campo \"Número de Identidad\": es obligatorio",
                messageOf(() -> CourierValidator.validateIdentityNumber("")));
    }

    @Test
    void should_reject_when_identityHasLetters() {
        assertEquals("Campo \"Número de Identidad\": solo puede contener números",
                messageOf(() -> CourierValidator.validateIdentityNumber("12AB5678")));
    }

    @Test
    void should_reject_when_identityLengthIsOutOfRange() {
        String expected = "Campo \"Número de Identidad\": debe tener entre 6 y 15 dígitos";
        assertEquals(expected, messageOf(() -> CourierValidator.validateIdentityNumber("12345")));
        assertEquals(expected, messageOf(() -> CourierValidator.validateIdentityNumber("1".repeat(16))));
    }

    // ---------- Patente ----------

    @Test
    void should_accept_when_plateIsAlphanumericAndInRange() {
        assertDoesNotThrow(() -> CourierValidator.validateLicensePlate("ABC123"));
        assertDoesNotThrow(() -> CourierValidator.validateLicensePlate("A".repeat(CourierValidator.PLATE_MAX)));
    }

    @Test
    void should_reject_when_plateIsBlank() {
        assertEquals(CourierValidator.PLATE_REQUIRED_MESSAGE, messageOf(() -> CourierValidator.validateLicensePlate(" ")));
    }

    @Test
    void should_reject_when_plateHasSymbols() {
        assertEquals(CourierValidator.PLATE_FORMAT_MESSAGE, messageOf(() -> CourierValidator.validateLicensePlate("AB-123")));
    }

    @Test
    void should_reject_when_plateLengthIsOutOfRange() {
        assertEquals(CourierValidator.PLATE_LENGTH_MESSAGE, messageOf(() -> CourierValidator.validateLicensePlate("ABC12")));
        assertEquals(CourierValidator.PLATE_LENGTH_MESSAGE, messageOf(() -> CourierValidator.validateLicensePlate("A".repeat(12))));
    }

    // ---------- Registro completo ----------

    @Test
    void should_accept_when_registrationIsValidWithPlate() {
        assertDoesNotThrow(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", VehicleType.MOTORCYCLE, "ABC123"));
    }

    @Test
    void should_accept_when_registrationIsValidWithoutPlate() {
        assertDoesNotThrow(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", VehicleType.BICYCLE, null));
    }

    @Test
    void should_reject_when_vehicleTypeIsNull() {
        assertEquals("El tipo de vehículo es obligatorio.", messageOf(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", null, null)));
    }

    @Test
    void should_reject_when_bicycleHasPlate() {
        assertEquals("Una bicicleta no puede tener patente.", messageOf(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", VehicleType.BICYCLE, "ABC123")));
    }

    @Test
    void should_reject_when_onFootHasPlate() {
        assertEquals("Un repartidor a pie no puede tener patente.", messageOf(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", VehicleType.ON_FOOT, "ABC123")));
    }

    @Test
    void should_reject_when_carHasNoPlate() {
        assertEquals(CourierValidator.PLATE_REQUIRED_MESSAGE, messageOf(() -> CourierValidator.validateRegistration(
                "Lopez", "Ana", "1155551234", "12345678", VehicleType.CAR, "")));
    }

    @Test
    void should_returnMessagePerVehicle_when_plateNotAllowed() {
        assertEquals("Una bicicleta no puede tener patente.", CourierValidator.noPlateMessage(VehicleType.BICYCLE));
        assertEquals("Un repartidor a pie no puede tener patente.", CourierValidator.noPlateMessage(VehicleType.ON_FOOT));
    }
}
