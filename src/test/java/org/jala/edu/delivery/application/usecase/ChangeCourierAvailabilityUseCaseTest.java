package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.DomainException;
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

/** Cambiar el estado de un repartidor entre AVAILABLE y OFFLINE. Un repartidor BUSY no puede cambiarse. */
@ExtendWith(MockitoExtension.class)
class ChangeCourierAvailabilityUseCaseTest {

    @Mock
    private CourierRepositoryPort courierRepository;

    private ChangeCourierAvailabilityUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ChangeCourierAvailabilityUseCase(courierRepository);
        lenient().when(courierRepository.save(any(Courier.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Courier courierWith(AvailabilityStatus status, boolean active) {
        return Courier.restore(CourierId.newId(), "user-1", "Ana Lopez", "1155551234", "12345678",
                VehicleType.MOTORCYCLE, "ABC123", status, active, Instant.now(), Instant.now());
    }

    private void stubFind(Courier courier) {
        when(courierRepository.findById(any(CourierId.class))).thenReturn(Optional.of(courier));
    }

    @Test
    void should_setAvailable_when_courierIsOffline() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.OFFLINE, true);
        stubFind(courier);

        // Act
        Courier result = useCase.execute(courier.getId().toString(), AvailabilityStatus.AVAILABLE);

        // Assert
        assertEquals(AvailabilityStatus.AVAILABLE, result.getAvailabilityStatus());
    }

    @Test
    void should_setOffline_when_courierIsAvailable() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.AVAILABLE, true);
        stubFind(courier);

        // Act
        Courier result = useCase.execute(courier.getId().toString(), AvailabilityStatus.OFFLINE);

        // Assert
        assertEquals(AvailabilityStatus.OFFLINE, result.getAvailabilityStatus());
    }

    @Test
    void should_saveCourier_when_statusChanges() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.OFFLINE, true);
        stubFind(courier);

        // Act
        useCase.execute(courier.getId().toString(), AvailabilityStatus.AVAILABLE);

        // Assert
        ArgumentCaptor<Courier> captor = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).save(captor.capture());
        assertEquals(AvailabilityStatus.AVAILABLE, captor.getValue().getAvailabilityStatus());
    }

    @Test
    void should_throwConflict_when_courierIsBusyAndTargetIsOffline() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.BUSY, true);
        stubFind(courier);
        String id = courier.getId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class,
                () -> useCase.execute(id, AvailabilityStatus.OFFLINE));

        // Assert
        assertEquals("El repartidor tiene un pedido asignado y no puede cambiar de estado.", ex.getMessage());
    }

    @Test
    void should_throwConflict_when_courierIsBusyAndTargetIsAvailable() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.BUSY, true);
        stubFind(courier);
        String id = courier.getId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class,
                () -> useCase.execute(id, AvailabilityStatus.AVAILABLE));

        // Assert
        assertEquals("El repartidor tiene un pedido asignado y no puede cambiar de estado.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflict_when_targetIsBusy() {
        // Arrange
        String id = CourierId.newId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class,
                () -> useCase.execute(id, AvailabilityStatus.BUSY));

        // Assert
        assertEquals("Solo se puede cambiar a AVAILABLE u OFFLINE.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwConflict_when_targetIsNull() {
        // Arrange
        String id = CourierId.newId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class, () -> useCase.execute(id, null));

        // Assert
        assertEquals("Solo se puede cambiar a AVAILABLE u OFFLINE.", ex.getMessage());
    }

    @Test
    void should_throwConflict_when_courierDoesNotExist() {
        // Arrange
        when(courierRepository.findById(any(CourierId.class))).thenReturn(Optional.empty());
        String id = CourierId.newId().toString();

        // Act
        ConflictException ex = assertThrows(ConflictException.class,
                () -> useCase.execute(id, AvailabilityStatus.AVAILABLE));

        // Assert
        assertEquals("Repartidor no encontrado.", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }

    @Test
    void should_throwDomainException_when_inactiveCourierGoesAvailable() {
        // Arrange
        Courier courier = courierWith(AvailabilityStatus.OFFLINE, false);
        stubFind(courier);
        String id = courier.getId().toString();

        // Act
        DomainException ex = assertThrows(DomainException.class,
                () -> useCase.execute(id, AvailabilityStatus.AVAILABLE));

        // Assert
        assertEquals("El repartidor está dado de baja", ex.getMessage());
        verify(courierRepository, never()).save(any());
    }
}
