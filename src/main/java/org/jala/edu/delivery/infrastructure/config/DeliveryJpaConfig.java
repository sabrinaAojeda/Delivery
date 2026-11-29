package org.jala.edu.delivery.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "org.jala.edu")
public class DeliveryJpaConfig {
}
