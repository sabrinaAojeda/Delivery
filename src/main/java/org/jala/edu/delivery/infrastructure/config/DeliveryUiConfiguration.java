package org.jala.edu.delivery.infrastructure.config;

import org.jala.edu.core.infrastructure.ui.NavigationItem;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
public class DeliveryUiConfiguration {

    public static final String MAIN_VIEW = "/org/jala/edu/delivery/infrastructure/adapter/in/ui/delivery-main.fxml";
    public static final String EARNINGS_VIEW = "/org/jala/edu/delivery/infrastructure/adapter/in/ui/earnings-view.fxml";
    public static final String REGISTER_COURIER_VIEW = "/org/jala/edu/delivery/infrastructure/adapter/in/ui/register-courier.fxml";
    public static final String LIST_COURIERS_VIEW = "/org/jala/edu/delivery/infrastructure/adapter/in/ui/list-couriers.fxml";
    public static final String COURIER_PROFILE_VIEW = "/org/jala/edu/delivery/infrastructure/adapter/in/ui/courier-profile.fxml";

    @Bean
    @Order(400)
    public NavigationItem deliveryNavigationItem() {
        return new NavigationItem("Deliveries", MAIN_VIEW);
    }

    @Bean
    @Order(401)
    public NavigationItem registerCourierNavigationItem() {
        return new NavigationItem("Registrarse como repartidor", REGISTER_COURIER_VIEW);
    }

    @Bean
    @Order(402)
    public NavigationItem courierProfileNavigationItem() {
        return new NavigationItem("Perfil", COURIER_PROFILE_VIEW);
    }

    @Bean
    @Order(403)
    public NavigationItem commissionsNavigationItem() {
        return new NavigationItem("Comisiones", EARNINGS_VIEW);
    }
}
