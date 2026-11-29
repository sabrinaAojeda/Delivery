package org.jala.edu.delivery.application.usecase;

import java.util.UUID;
import org.jala.edu.core.application.port.out.UserRoleChangePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El repartidor se da de baja: se desactiva el repartidor (baja lógica) y su usuario vuelve a
 * tener rol {@code CUSTOMER}. Si el cambio de rol falla, la baja se revierte.
 */
@Service
public class ResignAsCourierUseCase {

    static final String CUSTOMER_ROLE = "CUSTOMER";

    private final DeactivateCourierUseCase deactivateCourier;
    private final UserRoleChangePort userRoleChange;

    public ResignAsCourierUseCase(DeactivateCourierUseCase deactivateCourier, UserRoleChangePort userRoleChange) {
        this.deactivateCourier = deactivateCourier;
        this.userRoleChange = userRoleChange;
    }

    @Transactional
    public void execute(UUID userId, String courierId) {
        deactivateCourier.execute(courierId);
        userRoleChange.changeRole(userId, CUSTOMER_ROLE);
    }
}
