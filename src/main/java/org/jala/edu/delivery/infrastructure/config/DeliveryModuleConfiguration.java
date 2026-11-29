package org.jala.edu.delivery.infrastructure.config;

import org.jala.edu.core.application.port.out.UserRoleChangePort;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.usecase.BecomeCourierUseCase;
import org.jala.edu.delivery.application.usecase.RegisterCourierUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DeliveryModuleConfiguration {

    @Bean
    public RegisterCourierUseCase registerCourierUseCase(CourierRepositoryPort courierRepositoryPort) {
        return new RegisterCourierUseCase(courierRepositoryPort);
    }

    @Bean
    public BecomeCourierUseCase becomeCourierUseCase(RegisterCourierUseCase registerCourierUseCase,
                                                     CourierRepositoryPort courierRepositoryPort,
                                                     UserRoleChangePort userRoleChangePort) {
        return new BecomeCourierUseCase(registerCourierUseCase, courierRepositoryPort, userRoleChangePort);
    }
}
