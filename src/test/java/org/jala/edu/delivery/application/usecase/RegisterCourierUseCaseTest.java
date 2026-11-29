package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.RegisterCourierCommand;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegisterCourierUseCaseTest {

    private static final String PHONE_FORMAT_MESSAGE =
            "El teléfono solo debe contener números (sin espacios ni guiones).";
    private static final String PHONE_LENGTH_MESSAGE = "El teléfono debe tener entre 7 y 15 dígitos.";
    private static final String PLATE_FORMAT_MESSAGE =
            "La patente solo admite caracteres alfanuméricos (letras y números).";
    private static final String PLATE_LENGTH_MESSAGE = "La patente debe tener entre 6 y 11 caracteres.";

    @Mock
    private CourierRepositoryPort courierRepository;

    private RegisterCourierUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RegisterCourierUseCase(courierRepository);
    }



    private RegisterCourierCommand command(String userId, String lastName, String firstName, String phone,
                                           String identity, VehicleType vehicle, String plate) {
        return new RegisterCourierCommand(userId, lastName, firstName, phone, identity, vehicle, plate);
    }

    private RegisterCourierCommand validMotorcycle() {
        return command("user-1", "Lopez", "Ana", "1155551234", "12345678", VehicleType.MOTORCYCLE, "ABC123");
    }

    private RegisterCourierCommand withNames(String lastName, String firstName) {
        return command("user-1", lastName, firstName, "1155551234", "12345678", VehicleType.MOTORCYCLE, "ABC123");
    }

    private RegisterCourierCommand withPhone(String phone) {
        return command("user-1", "Lopez", "Ana", phone, "12345678", VehicleType.MOTORCYCLE, "ABC123");
    }

    private RegisterCourierCommand withVehicle(VehicleType vehicle, String plate) {
        return command("user-1", "Lopez", "Ana", "1155551234", "12345678", vehicle, plate);
    }

    private void stubSaveReturnsArgument() {
        when(courierRepository.save(any(Courier.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Courier capturedSavedCourier() {
        ArgumentCaptor<Courier> captor = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).save(captor.capture());
        return captor.getValue();
    }

    private DomainException assertDomainErrorAndNothingSaved(RegisterCourierCommand command) {
        DomainException exception = assertThrows(DomainException.class, () -> useCase.execute(command));
        verify(courierRepository, never()).save(any());
        return exception;
    }

    // ---------- Registro exitoso ----------

    @Test
    void should_saveCourierAsOfflineAndActive_when_dataIsValid() {
        // Arrange
        stubSaveReturnsArgument();

        // Act
        UUID id = useCase.execute(validMotorcycle());

        // Assert
        Courier saved = capturedSavedCourier();
        assertEquals(id, saved.getId().value());
        assertEquals("12345678", saved.getIdentityNumber());
        assertEquals(VehicleType.MOTORCYCLE, saved.getVehicleType());
        assertEquals("ABC123", saved.getLicensePlate());
        assertEquals(AvailabilityStatus.OFFLINE, saved.getAvailabilityStatus());
        assertTrue(saved.isActive());
    }

    @Test
    void should_composeFullNameAsFirstNameAndLastName_when_courierIsRegistered() {
        // Arrange
        stubSaveReturnsArgument();

        // Act
        useCase.execute(validMotorcycle());

        // Assert
        assertEquals("Ana Lopez", capturedSavedCourier().getFullName());
    }

    @Test
    void should_saveCourierWithoutPlate_when_vehicleIsBicycle() {
        // Arrange
        stubSaveReturnsArgument();

        // Act
        useCase.execute(withVehicle(VehicleType.BICYCLE, null));

        // Assert
        Courier saved = capturedSavedCourier();
        assertEquals(VehicleType.BICYCLE, saved.getVehicleType());
        assertNull(saved.getLicensePlate());
    }

    @Test
    void should_saveCourierWithoutPlate_when_vehicleIsOnFoot() {
        // Arrange
        stubSaveReturnsArgument();

        // Act
        useCase.execute(withVehicle(VehicleType.ON_FOOT, null));

        // Assert
        Courier saved = capturedSavedCourier();
        assertEquals(VehicleType.ON_FOOT, saved.getVehicleType());
        assertNull(saved.getLicensePlate());
    }

    @Test
    void should_saveCourier_when_phoneAndPlateHaveBoundaryLengths() {
        // Arrange
        stubSaveReturnsArgument();
        RegisterCourierCommand shortest =
                command("user-1", "Lopez", "Ana", "1234567", "11111111", VehicleType.CAR, "ABC123");
        RegisterCourierCommand longest =
                command("user-2", "Diaz", "Beto", "1".repeat(15), "22222222", VehicleType.CAR, "ABC12345678");

        // Act
        useCase.execute(shortest);
        useCase.execute(longest);

        // Assert
        verify(courierRepository, times(2)).save(any(Courier.class));
    }

    // ---------- Conflictos con datos ya registrados ----------

    @Test
    void should_throwConflictException_when_userIsAlreadyRegistered() {
        // Arrange
        when(courierRepository.existsByUserId("user-1")).thenReturn(true);

        // Act
        ConflictException exception = assertThrows(ConflictException.class,
                () -> useCase.execute(validMotorcycle()));

        // Assert
        assertTrue(exception.getMessage().contains("already registered as a courier"));
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflictException_when_identityNumberIsAlreadyRegistered() {
        // Arrange
        when(courierRepository.existsByIdentityNumber("12345678")).thenReturn(true);

        // Act
        ConflictException exception = assertThrows(ConflictException.class,
                () -> useCase.execute(validMotorcycle()));

        // Assert
        assertTrue(exception.getMessage().contains("identity number"));
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflictException_when_licensePlateIsAlreadyRegistered() {
        // Arrange
        when(courierRepository.existsByLicensePlate("ABC123")).thenReturn(true);

        // Act
        ConflictException exception = assertThrows(ConflictException.class,
                () -> useCase.execute(validMotorcycle()));

        // Assert
        assertTrue(exception.getMessage().contains("license plate"));
        verify(courierRepository, never()).save(any());
    }

    // ---------- Apellido y Nombre ----------

    @Test
    void should_throwDomainException_when_lastNameIsBlank() {
        // Arrange
        RegisterCourierCommand command = withNames(" ", "Ana");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Apellido\": es obligatorio", exception.getMessage());
    }

    @Test
    void should_throwDomainException_when_firstNameIsBlank() {
        // Arrange
        RegisterCourierCommand command = withNames("Lopez", "");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Nombre\": es obligatorio", exception.getMessage());
    }

    @Test
    void should_throwDomainException_when_firstNameContainsNumbers() {
        // Arrange
        RegisterCourierCommand command = withNames("Lopez", "Uli2es");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Nombre\": solo puede contener letras", exception.getMessage());
    }

    @Test
    void should_throwDomainException_when_lastNameContainsNumbers() {
        // Arrange
        RegisterCourierCommand command = withNames("Lop3z", "Ana");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Apellido\": solo puede contener letras", exception.getMessage());
    }

    @Test
    void should_throwDomainException_when_firstNameExceeds50Characters() {
        // Arrange
        RegisterCourierCommand command = withNames("Lopez", "a".repeat(51));

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Nombre\": máximo 50 caracteres", exception.getMessage());
    }

    @Test
    void should_throwDomainException_when_lastNameExceeds50Characters() {
        // Arrange
        RegisterCourierCommand command = withNames("a".repeat(51), "Ana");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals("Campo \"Apellido\": máximo 50 caracteres", exception.getMessage());
    }

    // ---------- Teléfono ----------

    @Test
    void should_throwFormatMessage_when_phoneContainsLetters() {
        // Arrange
        RegisterCourierCommand command = withPhone("11a5551234");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PHONE_FORMAT_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwFormatMessage_when_phoneContainsSpaces() {
        // Arrange
        RegisterCourierCommand command = withPhone("1155 551234");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PHONE_FORMAT_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwFormatMessage_when_phoneContainsHyphens() {
        // Arrange
        RegisterCourierCommand command = withPhone("1155-551234");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PHONE_FORMAT_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwLengthMessage_when_phoneHasLessThan7Digits() {
        // Arrange
        RegisterCourierCommand command = withPhone("123456");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PHONE_LENGTH_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwLengthMessage_when_phoneHasMoreThan15Digits() {
        // Arrange
        RegisterCourierCommand command = withPhone("1".repeat(16));

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PHONE_LENGTH_MESSAGE, exception.getMessage());
    }

    // ---------- Número de identidad ----------

    @Test
    void should_throwDomainException_when_identityNumberContainsLetters() {
        // Arrange
        RegisterCourierCommand command =
                command("user-1", "Lopez", "Ana", "1155551234", "12a45678", VehicleType.MOTORCYCLE, "ABC123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertTrue(exception.getMessage().contains("Identidad"));
    }

    // ---------- Vehículo y patente ----------

    @Test
    void should_throwDomainException_when_bicycleHasPlate() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.BICYCLE, "ABC123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertTrue(exception.getMessage().contains("bicicleta"));
    }

    @Test
    void should_throwDomainException_when_onFootCourierHasPlate() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.ON_FOOT, "ABC123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertTrue(exception.getMessage().contains("a pie"));
    }

    @Test
    void should_throwDomainException_when_motorcycleHasNoPlate() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.MOTORCYCLE, null);

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertTrue(exception.getMessage().contains("La patente es obligatoria"));
    }

    @Test
    void should_throwDomainException_when_carHasBlankPlate() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.CAR, "  ");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertTrue(exception.getMessage().contains("La patente es obligatoria"));
    }

    @Test
    void should_throwFormatMessage_when_plateContainsSymbols() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.CAR, "AB-123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PLATE_FORMAT_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwFormatMessage_when_plateContainsSpaces() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.CAR, "AB 123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PLATE_FORMAT_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwLengthMessage_when_plateHasLessThan6Characters() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.MOTORCYCLE, "AB123");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PLATE_LENGTH_MESSAGE, exception.getMessage());
    }

    @Test
    void should_throwLengthMessage_when_plateHasMoreThan11Characters() {
        // Arrange
        RegisterCourierCommand command = withVehicle(VehicleType.MOTORCYCLE, "ABC123456789");

        // Act
        DomainException exception = assertDomainErrorAndNothingSaved(command);

        // Assert
        assertEquals(PLATE_LENGTH_MESSAGE, exception.getMessage());
    }
}
