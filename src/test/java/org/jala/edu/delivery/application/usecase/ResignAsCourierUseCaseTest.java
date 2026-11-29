package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.UUID;
import org.jala.edu.core.application.port.out.UserRoleChangePort;
import org.jala.edu.core.domain.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResignAsCourierUseCaseTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String COURIER_ID = "courier-1";

    @Mock private DeactivateCourierUseCase deactivateCourier;
    @Mock private UserRoleChangePort userRoleChange;

    private ResignAsCourierUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ResignAsCourierUseCase(deactivateCourier, userRoleChange);
    }

    @Test
    void deactivatesCourierAndSwitchesRoleToCustomer() {
        useCase.execute(USER_ID, COURIER_ID);

        verify(deactivateCourier).execute(COURIER_ID);
        verify(userRoleChange).changeRole(USER_ID, "CUSTOMER");
    }

    @Test
    void doesNotChangeRoleWhenDeactivationFails() {
        doThrow(new ConflictException("ocupado")).when(deactivateCourier).execute(COURIER_ID);

        assertThrows(ConflictException.class, () -> useCase.execute(USER_ID, COURIER_ID));
        verify(userRoleChange, never()).changeRole(USER_ID, "CUSTOMER");
    }
}
