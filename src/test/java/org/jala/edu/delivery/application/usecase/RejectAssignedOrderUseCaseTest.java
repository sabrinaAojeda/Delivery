package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.application.port.out.DeliveryRejectionRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.DeliveryRejection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RejectAssignedOrderUseCaseTest {

    private static final String ORDER_ID = "ORDER-1";
    private static final String COURIER_ID = "11111111-1111-1111-1111-111111111111";
    private static final String OTHER_COURIER_ID = "22222222-2222-2222-2222-222222222222";
    private static final String REASON = "Vehicle repair";

    @Mock
    private DeliveryAssignmentRepositoryPort assignmentPort;
    @Mock
    private CourierRepositoryPort courierPort;
    @Mock
    private DeliveryRejectionRepositoryPort rejectionPort;

    private RejectAssignedOrderUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new RejectAssignedOrderUseCase(assignmentPort, courierPort, rejectionPort);
    }

    @Test
    void should_recordRejectionAndReleaseCourier_when_assignedCourierProvidesReason() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        Courier courier = courier(COURIER_ID, AvailabilityStatus.BUSY);
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(assignment));
        when(courierPort.findById(CourierId.of(COURIER_ID)))
                .thenReturn(Optional.of(courier));
        when(assignmentPort.save(any(DeliveryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(courierPort.save(courier)).thenReturn(courier);
        ArgumentCaptor<DeliveryRejection> rejectionCaptor =
                ArgumentCaptor.forClass(DeliveryRejection.class);

        // Act
        DeliveryAssignment result = useCase.execute(ORDER_ID, COURIER_ID, REASON);

        // Assert
        assertEquals("CANCELLED", result.getCurrentStatus());
        assertEquals(REASON, result.getRejectionReason());
        assertNotNull(result.getRejectedAt());
        assertNull(result.getCompletedAt());
        assertEquals(AvailabilityStatus.AVAILABLE, courier.getAvailabilityStatus());
        verify(assignmentPort).save(assignment);
        verify(rejectionPort).save(rejectionCaptor.capture());
        assertEquals(ORDER_ID, rejectionCaptor.getValue().orderId());
        assertEquals(COURIER_ID, rejectionCaptor.getValue().courierId());
        assertEquals(REASON, rejectionCaptor.getValue().reason());
        assertNotNull(rejectionCaptor.getValue().rejectedAt());
    }

    @Test
    void should_rejectWithoutPersisting_when_reasonIsBlank() {
        // Arrange / Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, COURIER_ID, " "));
        verifyNoInteractions(assignmentPort, courierPort, rejectionPort);
    }

    @Test
    void should_rejectWithoutPersisting_when_reasonExceeds255Characters() {
        // Arrange
        String longReason = "x".repeat(256);

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, COURIER_ID, longReason));
        verifyNoInteractions(assignmentPort, courierPort, rejectionPort);
    }

    @Test
    void should_preserveAssignment_when_anotherCourierAttemptsRejection() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(assignment));

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, OTHER_COURIER_ID, REASON));
        verify(assignmentPort, never()).save(any());
        verifyNoInteractions(courierPort, rejectionPort);
    }

    @Test
    void should_preserveAcceptedAssignment_when_rejectionArrivesLate() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        assignment.accept();
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(assignment));

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, COURIER_ID, REASON));
        verify(assignmentPort, never()).save(any());
        verifyNoInteractions(courierPort, rejectionPort);
    }

    @Test
    void should_preserveReassignedAndAcceptedOrder_when_previousCourierRejectsLate() {
        // Arrange
        DeliveryAssignment assignment = new DeliveryAssignment(ORDER_ID, OTHER_COURIER_ID);
        assignment.accept();
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.of(assignment));

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, COURIER_ID, REASON));
        assertEquals(OTHER_COURIER_ID, assignment.getCourierId());
        assertNotNull(assignment.getAcceptedAt());
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        verify(assignmentPort, never()).save(any());
        verifyNoInteractions(courierPort, rejectionPort);
    }

    @Test
    void should_rejectRequest_when_orderHasNoActiveAssignment() {
        // Arrange
        when(assignmentPort.findActiveByOrderIdWithLock(ORDER_ID))
                .thenReturn(Optional.empty());

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(ORDER_ID, COURIER_ID, REASON));
        verifyNoInteractions(courierPort, rejectionPort);
    }

    private Courier courier(String id, AvailabilityStatus status) {
        Instant now = Instant.now();
        return Courier.restore(
                CourierId.of(id),
                "user-" + id,
                "Test Courier",
                "1155551234",
                "identity-" + id,
                VehicleType.BICYCLE,
                null,
                status,
                true,
                now,
                now);
    }
}
