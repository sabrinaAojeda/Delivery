package org.jala.edu.delivery.application.usecase;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.DeliveryRejection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderAssignmentUseCaseTest {

    private static final String ORDER_ID = "33333333-3333-3333-3333-333333333333";
    private static final String COURIER_ID = "11111111-1111-1111-1111-111111111111";
    private static final String SECOND_COURIER_ID = "22222222-2222-2222-2222-222222222222";

    @Mock
    private CourierRepositoryPort courierPort;
    @Mock
    private DeliveryAssignmentRepositoryPort assignmentPort;

    private OrderAssignmentUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new OrderAssignmentUseCase(courierPort, assignmentPort);
    }

    @Test
    void should_createPendingOffer_when_availableCourierHasNoActiveAssignment() {
        // Arrange
        Courier courier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(courier));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.empty());
        when(assignmentPort.save(any(DeliveryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Optional<DeliveryAssignment> result = useCase.execute(ORDER_ID);

        // Assert
        DeliveryAssignment assignment = result.orElseThrow();
        assertEquals(ORDER_ID, assignment.getOrderId());
        assertEquals(COURIER_ID, assignment.getCourierId());
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        assertEquals(AvailabilityStatus.AVAILABLE, courier.getAvailabilityStatus());
        verify(assignmentPort).save(assignment);
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_skipUnavailableCouriers_when_selectingAnEligibleCourier() {
        // Arrange
        Courier busyCourier = courier(COURIER_ID, AvailabilityStatus.BUSY, true);
        Courier offlineCourier = courier(SECOND_COURIER_ID, AvailabilityStatus.OFFLINE, true);
        Courier availableCourier = courier("44444444-4444-4444-4444-444444444444",
                AvailabilityStatus.AVAILABLE, true);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(busyCourier, offlineCourier, availableCourier));
        when(assignmentPort.findActiveByCourierId(availableCourier.getId().toString()))
                .thenReturn(Optional.empty());
        when(assignmentPort.save(any(DeliveryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        DeliveryAssignment result = useCase.execute(ORDER_ID).orElseThrow();

        // Assert
        assertEquals(availableCourier.getId().toString(), result.getCourierId());
        verify(assignmentPort, never()).findActiveByCourierId(busyCourier.getId().toString());
        verify(assignmentPort, never()).findActiveByCourierId(offlineCourier.getId().toString());
    }

    @Test
    void should_notSelectBusyCourier_when_noOtherCourierIsAvailable() {
        // Arrange
        Courier busyCourier = courier(COURIER_ID, AvailabilityStatus.BUSY, true);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(busyCourier));

        // Act
        Optional<DeliveryAssignment> result = useCase.execute(ORDER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(assignmentPort, never()).findActiveByCourierId(COURIER_ID);
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_notSelectInactiveCourier_when_noOtherCourierIsAvailable() {
        // Arrange
        Courier inactiveCourier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, false);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(inactiveCourier));

        // Act
        Optional<DeliveryAssignment> result = useCase.execute(ORDER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(assignmentPort, never()).findActiveByCourierId(COURIER_ID);
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_rejectAssignment_when_orderAlreadyHasActiveAssignment() {
        // Arrange
        DeliveryAssignment activeAssignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        when(assignmentPort.findActiveByOrderId(ORDER_ID)).thenReturn(Optional.of(activeAssignment));

        // Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(ORDER_ID));
        verify(assignmentPort).findActiveByOrderId(ORDER_ID);
        verify(assignmentPort, never()).findByOrderId(ORDER_ID);
        verify(courierPort, never()).findAll();
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
    }

    @Test
    void should_skipCourierWithPendingOffer_when_anotherCourierIsAvailable() {
        // Arrange
        Courier courier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        Courier nextCourier = courier(SECOND_COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        DeliveryAssignment pendingAssignment = new DeliveryAssignment("55555555-5555-5555-5555-555555555555",
                COURIER_ID);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(courier, nextCourier));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(pendingAssignment));
        when(assignmentPort.findActiveByCourierId(SECOND_COURIER_ID)).thenReturn(Optional.empty());
        when(assignmentPort.save(any(DeliveryAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        DeliveryAssignment result = useCase.execute(ORDER_ID).orElseThrow();

        // Assert
        assertEquals(SECOND_COURIER_ID, result.getCourierId());
        assertEquals("ASSIGNED", result.getCurrentStatus());
        assertNull(result.getAcceptedAt());
        verify(assignmentPort, never()).save(pendingAssignment);
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_notOfferAnotherOrderToCourierWithPendingAssignment_when_noOtherCourierIsAvailable() {
        // Arrange
        Courier courier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        DeliveryAssignment pendingAssignment = new DeliveryAssignment("55555555-5555-5555-5555-555555555555",
                COURIER_ID);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(courier));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.of(pendingAssignment));

        // Act
        Optional<DeliveryAssignment> result = useCase.execute(ORDER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_notCreateAssignment_when_noCourierIsAvailable() {
        // Arrange
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of());

        // Act
        Optional<DeliveryAssignment> result = useCase.execute(ORDER_ID);

        // Assert
        assertTrue(result.isEmpty());
        verify(assignmentPort, never()).save(any(DeliveryAssignment.class));
        verify(assignmentPort, never()).findActiveByCourierId(any());
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_reassignRejectedOrder_when_anotherCourierIsAvailable() {
        // Arrange
        DeliveryAssignment cancelledAssignment = new DeliveryAssignment(ORDER_ID, COURIER_ID);
        cancelledAssignment.reject("Vehicle repair");
        DeliveryRejection rejectionHistory = DeliveryRejection.from(cancelledAssignment);
        Courier rejectingCourier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        Courier nextCourier = courier(SECOND_COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.of(cancelledAssignment));
        when(courierPort.findAll()).thenReturn(List.of(rejectingCourier, nextCourier));
        when(assignmentPort.findActiveByCourierId(SECOND_COURIER_ID)).thenReturn(Optional.empty());
        when(assignmentPort.save(cancelledAssignment)).thenReturn(cancelledAssignment);

        // Act
        DeliveryAssignment result = useCase.execute(ORDER_ID).orElseThrow();

        // Assert
        assertEquals(SECOND_COURIER_ID, result.getCourierId());
        assertEquals("ASSIGNED", result.getCurrentStatus());
        assertNull(result.getAcceptedAt());
        assertNull(result.getRejectionReason());
        assertNull(result.getRejectedAt());
        assertEquals(COURIER_ID, rejectionHistory.courierId());
        assertEquals("Vehicle repair", rejectionHistory.reason());
        assertEquals(cancelledAssignment.getId(), rejectionHistory.assignmentId());
        verify(assignmentPort, never()).findActiveByCourierId(COURIER_ID);
        verify(courierPort, never()).save(any(Courier.class));
    }

    @Test
    void should_rejectBlankOrderId_when_orderIdIsMissing() {
        // Arrange / Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(null));
        assertThrows(ConflictException.class, () -> useCase.execute(""));
        assertThrows(ConflictException.class, () -> useCase.execute(" "));
        verify(assignmentPort, never()).findByOrderId(any());
        verify(assignmentPort, never()).findActiveByOrderId(any());
        verify(courierPort, never()).findAll();
    }

    @Test
    void should_rejectConcurrentDuplicate_when_databaseConstraintFails() {
        // Arrange
        Courier courier = courier(COURIER_ID, AvailabilityStatus.AVAILABLE, true);
        when(assignmentPort.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        when(courierPort.findAll()).thenReturn(List.of(courier));
        when(assignmentPort.findActiveByCourierId(COURIER_ID)).thenReturn(Optional.empty());
        when(assignmentPort.save(any(DeliveryAssignment.class)))
                .thenThrow(new DataIntegrityViolationException("Unique active assignment"));

        // Act / Assert
        assertThrows(ConflictException.class, () -> useCase.execute(ORDER_ID));
        assertEquals(AvailabilityStatus.AVAILABLE, courier.getAvailabilityStatus());
        verify(courierPort, never()).save(any(Courier.class));
    }

    private Courier courier(String id, AvailabilityStatus status, boolean active) {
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
                active,
                now,
                now
        );
    }
}
