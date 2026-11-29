package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcceptOrderUseCaseTest {

  @Mock
  private DeliveryAssignmentRepositoryPort assignmentPort;

  @Mock
  private CourierRepositoryPort courierPort;

  private AcceptOrderUseCase useCase;
  private Courier dummyCourier;

  @BeforeEach
  void setUp() {
    useCase = new AcceptOrderUseCase(courierPort, assignmentPort);
    dummyCourier = Courier.register("USER-1", "User", "Test", "1234567", "123456", VehicleType.BICYCLE, null);
    dummyCourier.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
  }

  @Test
  void should_acceptOrder_when_courierIsAvailableAndOrderIsPending() {
    // Arrange
    String orderId = "ORDER-123";
    String courierId = dummyCourier.getId().toString();

    when(assignmentPort.findByOrderId(orderId)).thenReturn(Optional.empty());
    when(courierPort.findById(dummyCourier.getId())).thenReturn(Optional.of(dummyCourier));
    when(assignmentPort.save(any(DeliveryAssignment.class))).thenAnswer(inv -> inv.getArgument(0));
    when(courierPort.save(any(Courier.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    DeliveryAssignment result = useCase.execute(orderId, courierId);

    // Assert
    assertNotNull(result);
    assertEquals("ASSIGNED", result.getCurrentStatus());
    assertNotNull(result.getAcceptedAt());
    assertEquals(AvailabilityStatus.BUSY, dummyCourier.getAvailabilityStatus());
    verify(assignmentPort).save(any(DeliveryAssignment.class));
  }

  @Test
  void should_throwException_when_orderIsAlreadyDelivered() {
    // Arrange
    String orderId = "ORDER-123";
    DeliveryAssignment deliveredAssignment = new DeliveryAssignment(orderId, "OTHER-COURIER");
    deliveredAssignment.setCurrentStatus("DELIVERED");

    when(courierPort.findById(any())).thenReturn(Optional.of(dummyCourier));
    when(assignmentPort.findByOrderId(orderId)).thenReturn(Optional.of(deliveredAssignment));

    // Act & Assert
    ConflictException exception = assertThrows(ConflictException.class, () ->
        useCase.execute(orderId, dummyCourier.getId().toString()));

    assertTrue(exception.getMessage().contains("ya fue entregado"));
    verify(assignmentPort, never()).save(any());
  }

  @Test
  void should_throwException_when_courierIsBusy() {
    // Arrange
    dummyCourier.setAvailabilityStatus(AvailabilityStatus.BUSY);
    when(courierPort.findById(any())).thenReturn(Optional.of(dummyCourier));

    // Act & Assert
    assertThrows(ConflictException.class, () ->
        useCase.execute("ORDER-123", dummyCourier.getId().toString()));

    verify(assignmentPort, never()).save(any());
  }
}
