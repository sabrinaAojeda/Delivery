package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.jala.edu.core.application.port.out.UserRoleChangePort;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.delivery.application.port.BecomeCourierCommand;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BecomeCourierUseCaseTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private CourierRepositoryPort courierRepository;

    @Mock
    private UserRoleChangePort userRoleChange;

    private BecomeCourierUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new BecomeCourierUseCase(new RegisterCourierUseCase(courierRepository), courierRepository,
                userRoleChange);
    }

    private BecomeCourierCommand command(String role, VehicleType vehicle, String plate) {
        return new BecomeCourierCommand(USER_ID, role, "Ana", "Lopez", "1155551234", "12345678", vehicle, plate);
    }

    @Test
    void registersTheCourierLinkedToTheUserAndChangesTheRole() {
        // Arrange
        when(courierRepository.save(any(Courier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        UUID courierId = useCase.execute(command("CUSTOMER", VehicleType.MOTORCYCLE, "ABC123"));

        // Assert
        ArgumentCaptor<Courier> saved = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).save(saved.capture());
        assertEquals(USER_ID.toString(), saved.getValue().getUserId());
        assertEquals("Ana Lopez", saved.getValue().getFullName());
        assertEquals("1155551234", saved.getValue().getPhone());
        assertEquals("12345678", saved.getValue().getIdentityNumber());
        assertEquals(VehicleType.MOTORCYCLE, saved.getValue().getVehicleType());
        assertEquals("ABC123", saved.getValue().getLicensePlate());
        assertEquals(saved.getValue().getId().value(), courierId);
        verify(userRoleChange).changeRole(USER_ID, "COURIER");
    }

    @Test
    void rejectsUsersWhoAreNotCustomers() {
        // Act
        DomainException thrown = assertThrows(DomainException.class,
                () -> useCase.execute(command("ADMIN", VehicleType.BICYCLE, null)));

        // Assert
        assertEquals("Solo los clientes pueden registrarse como repartidor.", thrown.getMessage());
        verify(courierRepository, never()).save(any());
        verify(userRoleChange, never()).changeRole(any(), any());
    }

    @Test
    void doesNotChangeTheRoleWhenTheCourierDataIsInvalid() {
        // Act
        assertThrows(DomainException.class,
                () -> useCase.execute(command("CUSTOMER", VehicleType.MOTORCYCLE, null)));

        // Assert
        verify(courierRepository, never()).save(any());
        verify(userRoleChange, never()).changeRole(any(), any());
    }

    @Test
    void doesNotChangeTheRoleWhenTheUserIsAlreadyACourier() {
        // Arrange
        when(courierRepository.existsByUserId(USER_ID.toString())).thenReturn(true);

        // Act
        assertThrows(ConflictException.class,
                () -> useCase.execute(command("CUSTOMER", VehicleType.BICYCLE, null)));

        // Assert
        verify(courierRepository, never()).save(any());
        verify(userRoleChange, never()).changeRole(any(), any());
    }

    @Test
    void removesTheCourierWhenTheRoleChangeFails() {
        // Arrange
        when(courierRepository.save(any(Courier.class))).thenAnswer(invocation -> invocation.getArgument(0));
        RuntimeException failure = new RuntimeException("db down");
        doThrow(failure).when(userRoleChange).changeRole(eq(USER_ID), eq("COURIER"));

        // Act
        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> useCase.execute(command("CUSTOMER", VehicleType.ON_FOOT, null)));

        // Assert
        assertSame(failure, thrown);
        ArgumentCaptor<Courier> saved = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).save(saved.capture());
        verify(courierRepository).deleteById(saved.getValue().getId());
    }
}
