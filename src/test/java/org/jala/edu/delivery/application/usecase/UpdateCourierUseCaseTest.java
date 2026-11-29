package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.UpdateCourierCommand;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateCourierUseCaseTest {

    @Mock
    private CourierRepositoryPort courierRepository;

    private UpdateCourierUseCase useCase;
    private Courier existing;
    private String courierId;

    @BeforeEach
    void setUp() {
        useCase = new UpdateCourierUseCase(courierRepository);
        existing = Courier.register("user-1", "Lopez", "Ana", "1155551234", "12345678",
                VehicleType.MOTORCYCLE, "ABC123");
        courierId = existing.getId().value().toString();

        lenient().when(courierRepository.findById(any(CourierId.class)))
                .thenReturn(Optional.of(existing));
        lenient().when(courierRepository.save(any(Courier.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void should_updatePhoneVehicleAndPlateKeepingImmutableFields_when_dataIsValid() {
        var command = new UpdateCourierCommand(courierId, "1166667777", VehicleType.CAR, "XYZ789");

        useCase.execute(command);

        assertEquals("1166667777", existing.getPhone());
        assertEquals(VehicleType.CAR, existing.getVehicleType());
        assertEquals("XYZ789", existing.getLicensePlate());
        assertEquals("Ana Lopez", existing.getFullName());
        assertEquals("12345678", existing.getIdentityNumber());
        assertEquals("user-1", existing.getUserId());
        assertEquals(AvailabilityStatus.OFFLINE, existing.getAvailabilityStatus());
        assertTrue(existing.isActive());
        verify(courierRepository).save(existing);
    }

    @Test
    void should_removePlate_when_vehicleDoesNotRequireOne() {
        var command = new UpdateCourierCommand(courierId, "1155551234", VehicleType.BICYCLE, null);

        useCase.execute(command);

        assertEquals(VehicleType.BICYCLE, existing.getVehicleType());
        assertNull(existing.getLicensePlate());
        verify(courierRepository).save(existing);
    }

    @Test
    void should_notCheckPlateAvailability_when_plateDoesNotChange() {
        var command = new UpdateCourierCommand(courierId, "1155551234", VehicleType.MOTORCYCLE, "ABC123");

        useCase.execute(command);

        verify(courierRepository, never()).existsByLicensePlate(anyString());
    }

    @Test
    void should_throwConflictException_when_courierDoesNotExist() {
        when(courierRepository.findById(any(CourierId.class))).thenReturn(Optional.empty());
        var command = new UpdateCourierCommand(courierId, "1155551234", VehicleType.MOTORCYCLE, "ABC123");

        ConflictException ex = assertThrows(ConflictException.class, () -> useCase.execute(command));
        assertEquals("Repartidor no encontrado.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflictException_when_newPlateBelongsToAnotherCourier() {
        when(courierRepository.existsByLicensePlate("XYZ789")).thenReturn(true);
        var command = new UpdateCourierCommand(courierId, "1155551234", VehicleType.MOTORCYCLE, "XYZ789");

        ConflictException ex = assertThrows(ConflictException.class, () -> useCase.execute(command));
        assertEquals("La patente ya está registrada en otro vehículo.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_abortAndKeepState_when_domainValidationFails() {
        var blankPhone = new UpdateCourierCommand(courierId, " ", VehicleType.MOTORCYCLE, "ABC123");
        var invalidPhone = new UpdateCourierCommand(courierId, "11a5551234", VehicleType.MOTORCYCLE, "ABC123");
        var bicycleWithPlate = new UpdateCourierCommand(courierId, "1155551234", VehicleType.BICYCLE, "ABC123");
        var carWithoutPlate = new UpdateCourierCommand(courierId, "1155551234", VehicleType.CAR, null);
        var invalidPlate = new UpdateCourierCommand(courierId, "1155551234", VehicleType.CAR, "AB-12");

        assertThrows(DomainException.class, () -> useCase.execute(blankPhone));
        assertThrows(DomainException.class, () -> useCase.execute(invalidPhone));
        assertThrows(DomainException.class, () -> useCase.execute(bicycleWithPlate));
        assertThrows(DomainException.class, () -> useCase.execute(carWithoutPlate));
        assertThrows(DomainException.class, () -> useCase.execute(invalidPlate));

        verify(courierRepository, never()).save(any());
        assertEquals("1155551234", existing.getPhone());
        assertEquals(VehicleType.MOTORCYCLE, existing.getVehicleType());
        assertEquals("ABC123", existing.getLicensePlate());
    }
}
