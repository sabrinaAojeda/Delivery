package org.jala.edu.delivery.infrastructure.adapter.out.persistence.jpa;

import java.time.LocalDateTime;
import org.jala.edu.delivery.domain.model.DeliveryRejection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JpaDeliveryRejectionRepositoryAdapterTest {

    @Mock
    private DeliveryRejectionJpaRepository repository;

    private JpaDeliveryRejectionRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new JpaDeliveryRejectionRepositoryAdapter(repository);
    }

    @Test
    void should_mapAndReturnSavedRejection_when_repositoryPersistsEntity() {
        // Arrange
        LocalDateTime rejectedAt = LocalDateTime.of(2026, 11, 28, 12, 30);
        DeliveryRejection rejection = new DeliveryRejection(
                "rejection-1", "assignment-1", "order-1", "courier-1", "Vehicle repair", rejectedAt);
        when(repository.save(any(DeliveryRejectionJpaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<DeliveryRejectionJpaEntity> entityCaptor =
                ArgumentCaptor.forClass(DeliveryRejectionJpaEntity.class);

        // Act
        DeliveryRejection result = adapter.save(rejection);

        // Assert
        verify(repository).save(entityCaptor.capture());
        DeliveryRejectionJpaEntity savedEntity = entityCaptor.getValue();
        assertEquals(rejection.id(), savedEntity.getId());
        assertEquals(rejection.assignmentId(), savedEntity.getAssignmentId());
        assertEquals(rejection.orderId(), savedEntity.getOrderId());
        assertEquals(rejection.courierId(), savedEntity.getCourierId());
        assertEquals(rejection.reason(), savedEntity.getReason());
        assertEquals(rejectedAt, savedEntity.getRejectedAt());
        assertEquals(rejection, result);
    }

    @Test
    void should_propagateRepositoryFailure_when_saveFails() {
        // Arrange
        DeliveryRejection rejection = new DeliveryRejection(
                "assignment-1", "order-1", "courier-1", "Vehicle repair", LocalDateTime.now());
        IllegalStateException expected = new IllegalStateException("Persistence failed");
        when(repository.save(any(DeliveryRejectionJpaEntity.class))).thenThrow(expected);

        // Act / Assert
        IllegalStateException actual = assertThrows(IllegalStateException.class, () -> adapter.save(rejection));
        assertEquals(expected, actual);
    }
}
