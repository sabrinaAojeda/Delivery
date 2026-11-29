package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAssignedNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPendingOrderNotificationUseCaseTest {

    private static final String ORDER_ID = "ORDER-1";
    private static final String COURIER_ID = "COURIER-1";
    private static final String OTHER_COURIER_ID = "COURIER-2";

    @Mock
    private DeliveryAssignmentRepositoryPort assignmentPort;

    private GetPendingOrderNotificationUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetPendingOrderNotificationUseCase(assignmentPort);
    }

    @Test
    void should_returnNotificationForRecipient_when_assignmentIsPending() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        when(assignmentPort.findActiveByCourierId(COURIER_ID))
                .thenReturn(Optional.of(assignment));

        // Act
        Optional<OrderAssignedNotification> result = useCase.execute(COURIER_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(ORDER_ID, result.orElseThrow().orderId());
        assertEquals(COURIER_ID, result.orElseThrow().courierId());
        assertEquals(assignment.getAssignedAt(), result.orElseThrow().assignedAt());
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        verify(assignmentPort).findActiveByCourierId(COURIER_ID);
        verify(assignmentPort, never()).save(assignment);
    }

    @Test
    void should_notReturnNotification_when_orderWasAlreadyAccepted() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        assignment.accept();
        when(assignmentPort.findActiveByCourierId(COURIER_ID))
                .thenReturn(Optional.of(assignment));

        // Act
        Optional<OrderAssignedNotification> result = useCase.execute(COURIER_ID);

        // Assert
        assertFalse(result.isPresent());
        verify(assignmentPort, never()).save(assignment);
    }

    @Test
    void should_notReturnNotification_when_courierHasNoActiveAssignment() {
        // Arrange
        when(assignmentPort.findActiveByCourierId(COURIER_ID))
                .thenReturn(Optional.empty());

        // Act
        Optional<OrderAssignedNotification> result = useCase.execute(COURIER_ID);

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void should_returnEachNotificationOnlyToItsCourier_when_twoCouriersHavePendingAssignments() {
        // Arrange
        DeliveryAssignment firstAssignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        DeliveryAssignment secondAssignment = new DeliveryAssignment("ORDER-2", OTHER_COURIER_ID);
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(firstAssignment));
        when(assignmentPort.findActiveByCourierId(OTHER_COURIER_ID)).thenReturn(Optional.of(secondAssignment));

        // Act
        Optional<OrderAssignedNotification> firstResult = useCase.execute(COURIER_ID);
        Optional<OrderAssignedNotification> secondResult = useCase.execute(OTHER_COURIER_ID);

        // Assert
        assertEquals(COURIER_ID, firstResult.orElseThrow().courierId());
        assertEquals(ORDER_ID, firstResult.orElseThrow().orderId());
        assertEquals(OTHER_COURIER_ID, secondResult.orElseThrow().courierId());
        assertEquals("ORDER-2", secondResult.orElseThrow().orderId());
        assertEquals("ASSIGNED", firstAssignment.getCurrentStatus());
        assertNull(firstAssignment.getAcceptedAt());
        assertEquals("ASSIGNED", secondAssignment.getCurrentStatus());
        assertNull(secondAssignment.getAcceptedAt());
        verify(assignmentPort).findActiveByCourierId(COURIER_ID);
        verify(assignmentPort).findActiveByCourierId(OTHER_COURIER_ID);
        verify(assignmentPort, never()).save(firstAssignment);
        verify(assignmentPort, never()).save(secondAssignment);
    }

    @Test
    void should_notReturnOtherCourierAssignment_when_repositoryReturnsWrongCourier() {
        // Arrange
        DeliveryAssignment otherCourierAssignment = new DeliveryAssignment(ORDER_ID, OTHER_COURIER_ID);
        when(assignmentPort.findActiveByCourierId(COURIER_ID))
                .thenReturn(Optional.of(otherCourierAssignment));

        // Act
        Optional<OrderAssignedNotification> result = useCase.execute(COURIER_ID);

        // Assert
        assertTrue(result.isEmpty());
        assertEquals("ASSIGNED", otherCourierAssignment.getCurrentStatus());
        assertNull(otherCourierAssignment.getAcceptedAt());
        verify(assignmentPort, never()).save(otherCourierAssignment);
    }

    @Test
    void should_rejectQuery_when_courierIdIsBlank() {
        // Arrange / Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(" "));
    }
}
