package org.jala.edu.delivery.domain.courier;

import org.jala.edu.core.domain.exception.DomainException;

public class CourierValidator {

    public static final int NAME_MAX = 50;
    public static final int NAME_MIN = 2;
    public static final int PHONE_MIN = 7;
    public static final int PHONE_MAX = 15;
    public static final int IDENTITY_MIN = 6;
    public static final int IDENTITY_MAX = 15;
    public static final int PLATE_MIN = 6;
    public static final int PLATE_MAX = 11;

    public static final String PHONE_FORMAT_MESSAGE = "El teléfono solo debe contener números (sin espacios ni guiones).";
    public static final String PHONE_LENGTH_MESSAGE =
            "El teléfono debe tener entre " + PHONE_MIN + " y " + PHONE_MAX + " dígitos.";
    public static final String PLATE_FORMAT_MESSAGE = "La patente solo admite caracteres alfanuméricos (letras y números).";
    public static final String PLATE_LENGTH_MESSAGE =
            "La patente debe tener entre " + PLATE_MIN + " y " + PLATE_MAX + " caracteres.";
    public static final String PLATE_REQUIRED_MESSAGE = "La patente es obligatoria para una motocicleta o un auto.";

    /** Solo letras (con acentos y ñ); palabras separadas por un espacio, guion o apóstrofe. */
    private static final String NAME_REGEX = "^\\p{L}+(?:[ '\\-]\\p{L}+)*$";

    public static void validateLastName(String lastName) {
        validateName(lastName, "Apellido");
    }

    public static void validateFirstName(String firstName) {
        validateName(firstName, "Nombre");
    }

    private static void validateName(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new DomainException("Campo \"" + field + "\": es obligatorio");
        }
        String value = raw.strip();
        if (value.length() > NAME_MAX) {
            throw new DomainException("Campo \"" + field + "\": máximo " + NAME_MAX + " caracteres");
        }
        if (value.length() < NAME_MIN) {
            throw new DomainException("Campo \"" + field + "\": mínimo " + NAME_MIN + " caracteres");
        }
        if (!value.matches(NAME_REGEX)) {
            throw new DomainException("Campo \"" + field + "\": solo puede contener letras");
        }
    }

    public static void validatePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new DomainException("El teléfono es obligatorio.");
        }
        // Sin strip: un espacio (incluso al borde) es un formato inválido.
        if (!phone.matches("^[0-9]+$")) {
            throw new DomainException(PHONE_FORMAT_MESSAGE);
        }
        if (phone.length() < PHONE_MIN || phone.length() > PHONE_MAX) {
            throw new DomainException(PHONE_LENGTH_MESSAGE);
        }
    }

    public static void validateIdentityNumber(String identityNumber) {
        if (identityNumber == null || identityNumber.isBlank()) {
            throw new DomainException("Campo \"Número de Identidad\": es obligatorio");
        }
        String value = identityNumber.strip();
        if (!value.matches("^[0-9]+$")) {
            throw new DomainException("Campo \"Número de Identidad\": solo puede contener números");
        }
        if (value.length() < IDENTITY_MIN || value.length() > IDENTITY_MAX) {
            throw new DomainException("Campo \"Número de Identidad\": debe tener entre "
                    + IDENTITY_MIN + " y " + IDENTITY_MAX + " dígitos");
        }
    }

    /** Patente: solo letras y números, entre 6 y 11 caracteres. Se usa cuando el vehículo la exige. */
    public static void validateLicensePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new DomainException(PLATE_REQUIRED_MESSAGE);
        }
        String value = licensePlate.strip();
        if (!value.matches("^[A-Za-z0-9]+$")) {
            throw new DomainException(PLATE_FORMAT_MESSAGE);
        }
        if (value.length() < PLATE_MIN || value.length() > PLATE_MAX) {
            throw new DomainException(PLATE_LENGTH_MESSAGE);
        }
    }

    public static void validateRegistration(String lastName, String firstName, String phone,
                                            String identityNumber, VehicleType vehicleType, String licensePlate) {
        validateLastName(lastName);
        validateFirstName(firstName);
        validatePhone(phone);
        validateIdentityNumber(identityNumber);
        if (vehicleType == null) {
            throw new DomainException("El tipo de vehículo es obligatorio.");
        }

        boolean hasPlate = licensePlate != null && !licensePlate.isBlank();

        // Si es Motocicleta o Auto, la patente es obligatoria (alfanumérica, 6-11); Bicycle y A pie no llevan patente
        if (!vehicleType.requiresLicensePlate() && hasPlate) {
            throw new DomainException(noPlateMessage(vehicleType));
        }
        if (vehicleType.requiresLicensePlate()) {
            validateLicensePlate(licensePlate);
        }
    }

    static String noPlateMessage(VehicleType vehicleType) {
        return vehicleType == VehicleType.BICYCLE
                ? "Una bicicleta no puede tener patente."
                : "Un repartidor a pie no puede tener patente.";
    }
}
