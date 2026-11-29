package org.jala.edu.delivery.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URL;
import org.jala.edu.core.infrastructure.ui.NavigationItem;
import org.junit.jupiter.api.Test;

class DeliveryUiConfigurationTest {

    private final DeliveryUiConfiguration configuration = new DeliveryUiConfiguration();

    @Test
    void navigationButtonIsLabelledDeliveries() {
        String expectedTitle = "Deliveries";

        NavigationItem item = configuration.deliveryNavigationItem();

        assertThat(item.title()).isEqualTo(expectedTitle);
    }

    @Test
    void navigationButtonOpensAnExistingMainView() {
        NavigationItem item = configuration.deliveryNavigationItem();

        URL view = getClass().getResource(item.fxmlPath());

        assertThat(item.fxmlPath()).isEqualTo(DeliveryUiConfiguration.MAIN_VIEW);
        assertThat(view).as("FXML on the classpath: %s", item.fxmlPath()).isNotNull();
    }

    @Test
    void commissionsNavigationButtonOpensExistingEarningsView() {
        NavigationItem item = configuration.commissionsNavigationItem();

        URL view = getClass().getResource(item.fxmlPath());

        assertThat(item.title()).isEqualTo("Comisiones");
        assertThat(item.fxmlPath()).isEqualTo(DeliveryUiConfiguration.EARNINGS_VIEW);
        assertThat(view).as("FXML on the classpath: %s", item.fxmlPath()).isNotNull();
    }

    @Test
    void profileNavigationButtonOpensExistingCourierProfileView() {
        NavigationItem item = configuration.courierProfileNavigationItem();

        URL view = getClass().getResource(item.fxmlPath());

        assertThat(item.title()).isEqualTo("Perfil");
        assertThat(item.fxmlPath()).isEqualTo(DeliveryUiConfiguration.COURIER_PROFILE_VIEW);
        assertThat(view).as("FXML on the classpath: %s", item.fxmlPath()).isNotNull();
    }
}
