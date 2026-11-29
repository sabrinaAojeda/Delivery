package org.jala.edu.delivery.application.port;

import java.util.Optional;
import org.jala.edu.core.application.port.out.CrudRepositoryPort;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierId;

public interface CourierRepositoryPort extends CrudRepositoryPort<Courier, CourierId> {
    boolean existsByUserId(String userId);
    Optional<Courier> findByUserId(String userId);
    boolean existsByLicensePlate(String licensePlate);
    boolean existsByIdentityNumber(String identityNumber);

}
