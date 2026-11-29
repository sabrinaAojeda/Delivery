package org.jala.edu.delivery.application.usecase;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.NotFoundException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcceptAssignedOrderUseCaseTest {

    private static final String ORDER_ID = "ORDER-1";
    private static final String COURIER_ID = "11111111-1111-1111-1111-111111111111";
    private static final String OTHER_COURIER_ID = "22222222-2222-2222-2222-222222222222";

    @Mock
    private DeliveryAssignmentRepositoryPort assignmentPort;
    @Mock
    private CourierRepositoryPort courierPort;

    private AcceptAssignedOrderUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new AcceptAssignedOrderUseCase(assignmentPort, courierPort);
    }

    @Test
    void should_recordAcceptance_when_assignedCourierAcceptsPendingOrder() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(ORDER_ID, COURIER_ID);
        Courier courier = courier(COURIER_ID);
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID)).thenReturn(Optional.of(assignment));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(assignment));
        when(assignmentPort.save(assignment)).thenReturn(assignment);
        when(courierPort.findById(CourierId.of(COURIER_ID))).thenReturn(Optional.of(courier));
        when(courierPort.save(courier)).thenReturn(courier);

        // Act
        LocalDateTime startedAt = LocalDateTime.now();
        DeliveryAssignment result = useCase.execute(ORDER_ID, COURIER_ID);
        LocalDateTime completedAt = LocalDateTime.now();

        // Assert
        assertNotNull(result.getAcceptedAt());
        assertFalse(result.getAcceptedAt().isBefore(startedAt));
        assertFalse(result.getAcceptedAt().isAfter(completedAt));
        assertEquals("ASSIGNED", result.getCurrentStatus());
        assertEquals(AvailabilityStatus.BUSY, courier.getAvailabilityStatus());
        verify(assignmentPort).findActiveByOrderIdWithLock(ORDER_ID);
        verify(assignmentPort).save(assignment);
        verify(courierPort).save(courier);
    }

    @Test
    void should_rejectAcceptance_when_requesterIsNotAssignedCourier() {
        // Arrange
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(assignedOrder(ORDER_ID, COURIER_ID)));

        // Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(ORDER_ID, OTHER_COURIER_ID));
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_failAcceptance_when_orderHasNoActiveAssignment() {
        // Arrange
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID)).thenReturn(Optional.empty());

        // Act / Assert
        assertThrows(NotFoundException.class, () -> useCase.execute(ORDER_ID, COURIER_ID));
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_rejectSecondAcceptance_when_orderWasAlreadyAccepted() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(ORDER_ID, COURIER_ID);
        assignment.accept();
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID)).thenReturn(Optional.of(assignment));

        // Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(ORDER_ID, COURIER_ID));
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_rejectAcceptance_when_courierHasAnotherActiveDelivery() {
        // Arrange
        DeliveryAssignment requestedAssignment = assignedOrder(ORDER_ID, COURIER_ID);
        DeliveryAssignment existingAssignment = assignedOrder("ORDER-2", COURIER_ID);
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(requestedAssignment));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(existingAssignment));

        // Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(ORDER_ID, COURIER_ID));
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_notWrite_when_assignedCourierDoesNotExist() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(ORDER_ID, COURIER_ID);
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID)).thenReturn(Optional.of(assignment));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(assignment));
        when(courierPort.findById(CourierId.of(COURIER_ID))).thenReturn(Optional.empty());

        // Act / Assert
        assertThrows(NotFoundException.class, () -> useCase.execute(ORDER_ID, COURIER_ID));
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    private Courier courier(String courierId) {
        Instant now = Instant.now();
        return Courier.restore(
                CourierId.of(courierId),
                "user-" + courierId,
                "Test Courier",
                "1155551234",
                "identity-" + courierId,
                VehicleType.BICYCLE,
                null,
                AvailabilityStatus.AVAILABLE,
                true,
                now,
                now
        );
    }

    private DeliveryAssignment assignedOrder(String orderId, String courierId) {
        return new DeliveryAssignment(orderId, courierId);
    }
}
