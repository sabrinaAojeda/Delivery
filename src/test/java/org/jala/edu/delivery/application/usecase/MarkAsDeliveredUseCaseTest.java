package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.DeliveryAssignmentJpaRepository;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa.CourierCommissionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarkAsDeliveredUseCaseTest {

  @Mock
  private DeliveryAssignmentRepositoryPort assignmentPort;
  @Mock
  private CourierRepositoryPort courierPort;
  @Mock
  private DeliveryAssignmentJpaRepository assignmentJpaRepo;
  @Mock
  private CourierCommissionJpaRepository commissionRepo;

  private MarkAsDeliveredUseCase useCase;
  private DeliveryAssignment dummyAssignment;

  @BeforeEach
  void setUp() {
    useCase = new MarkAsDeliveredUseCase(assignmentPort, courierPort, assignmentJpaRepo, commissionRepo);
    dummyAssignment = new DeliveryAssignment("ORDER-123", "COURIER-1");
    dummyAssignment.setCurrentStatus("PICKED_UP");
    dummyAssignment.setConfirmationCode("1234");
  }

  @Test
  void should_throwException_when_codeIsIncorrect() {
    // Arrange
    String courierId = "COURIER-1";
    when(assignmentPort.findActiveByCourierId(courierId)).thenReturn(Optional.of(dummyAssignment));
    when(assignmentPort.save(any(DeliveryAssignment.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act & Assert
    ConflictException exception = assertThrows(ConflictException.class, () ->
        useCase.execute(courierId, "0000"));

    assertTrue(exception.getMessage().contains("Código incorrecto"));
    assertEquals(1, dummyAssignment.getFailedAttempts());
    verify(commissionRepo, never()).save(any());
  }
}
