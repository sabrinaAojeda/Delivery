package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Dar de baja (baja lógica) a un repartidor: queda inactivo y OFFLINE, salvo que tenga un pedido asignado. */
@ExtendWith(MockitoExtension.class)
class DeactivateCourierUseCaseTest {

    @Mock
    private CourierRepositoryPort courierRepository;

    private DeactivateCourierUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeactivateCourierUseCase(courierRepository);
        lenient().when(courierRepository.save(any(Courier.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Courier courierWith(AvailabilityStatus status) {
        return Courier.restore(CourierId.newId(), "user-1", "Ana Lopez", "1155551234", "12345678",
                VehicleType.MOTORCYCLE, "ABC123", status, true, Instant.now(), Instant.now());
    }

    private void stubFind(Courier courier) {
        when(courierRepository.findById(any(CourierId.class))).thenReturn(Optional.of(courier));
    }

    @Test
    void should_deactivateCourier_when_courierIsOffline() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.OFFLINE);
        stubFind(courier);

        // Act
        Courier result = useCase.execute(courier.getId().toString());

        // Assert
        assertFalse(result.isActive());
        assertEquals(AvailabilityStatus.OFFLINE, result.getAvailabilityStatus());
    }

    @Test
    void should_deactivateAndSetOffline_when_courierIsAvailable() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.AVAILABLE);
        stubFind(courier);

        // Act
        Courier result = useCase.execute(courier.getId().toString());

        // Assert
        assertFalse(result.isActive());
        assertEquals(AvailabilityStatus.OFFLINE, result.getAvailabilityStatus());
    }

    @Test
    void should_saveDeactivatedCourier_when_deactivationSucceeds() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.AVAILABLE);
        stubFind(courier);

        // Act
        useCase.execute(courier.getId().toString());

        // Assert
        ArgumentCaptor<Courier> captor = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).save(captor.capture());
        assertFalse(captor.getValue().isActive());
    }

    @Test
    void should_throwConflict_when_courierIsBusy() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.BUSY);
        stubFind(courier);
        String id = courier.getId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class, () -> useCase.execute(id));

        // Assert
        assertEquals("El repartidor tiene un pedido asignado y no se puede dar de baja.", ex.getMessage());
    }

    @Test
    void should_notSave_when_courierIsBusy() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.BUSY);
        stubFind(courier);
        String id = courier.getId().toString();

        // Act
        assertThrows(ConflictException.class, () -> useCase.execute(id));

        // Assert
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflict_when_courierDoesNotExist() {
        // Arrange
        when(courierRepository.findById(any(CourierId.class))).thenReturn(Optional.empty());
        String id = CourierId.newId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class, () -> useCase.execute(id));

        // Assert
        assertEquals("Repartidor no encontrado.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }
}
