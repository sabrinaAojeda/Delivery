package org.jala.edu.delivery.application.usecase;

import java.util.Optional;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.NotFoundException;
import org.jala.edu.delivery.application.dto.AssignedOrderAddressQuery;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.application.port.out.OrderDetailsRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAssignedOrderAddressesUseCaseTest {

    private static final String ORDER_ID = "ORDER-1";
    private static final String COURIER_ID = "COURIER-1";
    private static final String OTHER_COURIER_ID = "COURIER-2";
    private static final String MERCHANT_ADDRESS = "Av. Principal 123";
    private static final String CUSTOMER_ADDRESS = "Calle Los Notros 123";

    @Mock
    private DeliveryAssignmentRepositoryPort assignmentPort;
    @Mock
    private OrderDetailsRepositoryPort orderDetailsPort;

    private GetAssignedOrderAddressesUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetAssignedOrderAddressesUseCase(assignmentPort, orderDetailsPort);
    }

    @Test
    void should_returnBothAddresses_when_requesterIsAssignedCourier() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(COURIER_ID);
        OrderAddressDetails addresses = new OrderAddressDetails(
                ORDER_ID, "Comercio de prueba", MERCHANT_ADDRESS, CUSTOMER_ADDRESS);
        when(assignmentPort.findActiveByOrderId(ORDER_ID)).thenReturn(Optional.of(assignment));
        when(orderDetailsPort.findAddressDetailsByOrderId(ORDER_ID)).thenReturn(Optional.of(addresses));

        // Act
        OrderAddressDetails result = useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID));

        // Assert
        assertEquals(MERCHANT_ADDRESS, result.merchantAddress());
        assertEquals(CUSTOMER_ADDRESS, result.customerAddress());
        assertTrue(result.unavailableAddressMessages().isEmpty());
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        verify(assignmentPort, never()).save(assignment);
    }

    @Test
    void should_denyAddressLookup_when_requesterIsAnotherCourier() {
        // Arrange
        when(assignmentPort.findActiveByOrderId(ORDER_ID))
                .thenReturn(Optional.of(assignedOrder(COURIER_ID)));

        // Act / Assert
        assertThrows(ConflictException.class,
                () -> useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, OTHER_COURIER_ID)));
        verify(orderDetailsPort, never()).findAddressDetailsByOrderId(ORDER_ID);
    }

    @Test
    void should_failLookup_when_orderHasNoActiveAssignment() {
        // Arrange
        when(assignmentPort.findActiveByOrderId(ORDER_ID)).thenReturn(Optional.empty());

        // Act / Assert
        assertThrows(NotFoundException.class,
                () -> useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID)));
        verify(orderDetailsPort, never()).findAddressDetailsByOrderId(ORDER_ID);
    }

    @Test
    void should_reportMissingCustomerAddress_when_onlyDestinationIsUnavailable() {
        // Arrange
        when(assignmentPort.findActiveByOrderId(ORDER_ID))
                .thenReturn(Optional.of(assignedOrder(COURIER_ID)));
        when(orderDetailsPort.findAddressDetailsByOrderId(ORDER_ID))
                .thenReturn(Optional.of(new OrderAddressDetails(ORDER_ID, "Comercio", MERCHANT_ADDRESS, null)));

        // Act
        OrderAddressDetails result = useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID));

        // Assert
        assertEquals(MERCHANT_ADDRESS, result.merchantAddress());
        assertNull(result.customerAddress());
        assertEquals(1, result.unavailableAddressMessages().size());
        assertEquals("No está disponible la dirección de entrega del cliente.",
                result.unavailableAddressMessages().getFirst());
    }

    @Test
    void should_reportMissingMerchantAddress_when_onlyPickupAddressIsUnavailable() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(COURIER_ID);
        when(assignmentPort.findActiveByOrderId(ORDER_ID))
                .thenReturn(Optional.of(assignment));
        when(orderDetailsPort.findAddressDetailsByOrderId(ORDER_ID))
                .thenReturn(Optional.of(new OrderAddressDetails(ORDER_ID, "Comercio", null, CUSTOMER_ADDRESS)));

        // Act
        OrderAddressDetails result = useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID));

        // Assert
        assertNull(result.merchantAddress());
        assertEquals(CUSTOMER_ADDRESS, result.customerAddress());
        assertEquals(1, result.unavailableAddressMessages().size());
        assertEquals("No está disponible la dirección del comercio de origen.",
                result.unavailableAddressMessages().getFirst());
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        verify(assignmentPort, never()).save(assignment);
    }

    @Test
    void should_rejectDetailsForAnotherOrder_when_repositoryReturnsMismatchedOrderId() {
        // Arrange
        DeliveryAssignment assignment = assignedOrder(COURIER_ID);
        when(assignmentPort.findActiveByOrderId(ORDER_ID)).thenReturn(Optional.of(assignment));
        when(orderDetailsPort.findAddressDetailsByOrderId(ORDER_ID))
                .thenReturn(Optional.of(new OrderAddressDetails("ORDER-2", "Comercio", "Origen", "Destino")));

        // Act / Assert
        assertThrows(NotFoundException.class,
                () -> useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID)));
        assertEquals("ASSIGNED", assignment.getCurrentStatus());
        assertNull(assignment.getAcceptedAt());
        verify(assignmentPort, never()).save(assignment);
    }

    @Test
    void should_reportEachMissingAddress_when_bothAddressesAreUnavailable() {
        // Arrange
        when(assignmentPort.findActiveByOrderId(ORDER_ID))
                .thenReturn(Optional.of(assignedOrder(COURIER_ID)));
        when(orderDetailsPort.findAddressDetailsByOrderId(ORDER_ID))
                .thenReturn(Optional.of(new OrderAddressDetails(ORDER_ID, "Comercio", " ", null)));

        // Act
        OrderAddressDetails result = useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, COURIER_ID));

        // Assert
        assertNull(result.merchantAddress());
        assertNull(result.customerAddress());
        assertEquals(2, result.unavailableAddressMessages().size());
        assertTrue(result.unavailableAddressMessages().getFirst().contains("comercio de origen"));
        assertTrue(result.unavailableAddressMessages().getLast().contains("entrega del cliente"));
    }

    @Test
    void should_rejectInvalidQuery_when_orderOrCourierIdIsBlank() {
        // Arrange / Act / Assert
        assertThrows(IllegalArgumentException.class,
                () -> useCase.execute(new AssignedOrderAddressQuery("", COURIER_ID)));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.execute(new AssignedOrderAddressQuery(ORDER_ID, " ")));
    }

    private DeliveryAssignment assignedOrder(String courierId) {
        return new DeliveryAssignment(ORDER_ID, courierId);
    }
}
