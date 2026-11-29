package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import static org.jala.edu.core.infrastructure.ui.FormBindings.optionalText;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import lombok.RequiredArgsConstructor;
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.core.domain.session.AuthenticatedUser;
import org.jala.edu.core.infrastructure.session.UserSession;
import org.jala.edu.core.infrastructure.ui.BackgroundTasks;
import org.jala.edu.core.infrastructure.ui.ErrorMessages;
import org.jala.edu.delivery.application.port.BecomeCourierCommand;
import org.jala.edu.delivery.application.usecase.BecomeCourierUseCase;
import org.jala.edu.delivery.domain.courier.CourierValidator;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * "Register as a courier" screen for a logged-in customer ({@code register-courier.fxml}).
 * Name and email come from the session; the user only types the phone, identity number,
 * vehicle and plate. On success the session is refreshed with the {@code COURIER} role.
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
@RequiredArgsConstructor
public class RegisterCourierController {

    private static final String CUSTOMER_ROLE = "CUSTOMER";
    private static final String COURIER_ROLE = "COURIER";
    private static final String PLATE_LABEL = "Patente";
    private static final String PLATE_LABEL_REQUIRED = "Patente *";

    private final BecomeCourierUseCase becomeCourierUseCase;
    private final UserSession userSession;

    @FXML private GridPane form;
    @FXML private Label fullNameLabel;
    @FXML private Label emailLabel;
    @FXML private TextField phoneField;
    @FXML private TextField identityNumberField;
    @FXML private ComboBox<VehicleType> vehicleTypeComboBox;
    @FXML private Label licensePlateLabel;
    @FXML private TextField licensePlateField;
    @FXML private Button registerButton;
    @FXML private Label messageLabel;

    private AuthenticatedUser user;

    @FXML
    void initialize() {
        user = userSession.getCurrentUser().filter(u -> CUSTOMER_ROLE.equals(u.role())).orElse(null);
        if (user == null) {
            form.setDisable(true);
            registerButton.setDisable(true);
            showMessage("Solo los clientes pueden registrarse como repartidor.", "error");
            return;
        }

        fullNameLabel.setText(user.fullName());
        emailLabel.setText(user.email());

        vehicleTypeComboBox.getItems().setAll(VehicleType.values());
        CourierFieldFilters.phoneField(phoneField, msg -> showMessage(msg, "error"));
        CourierFieldFilters.identityNumberField(identityNumberField, msg -> showMessage(msg, "error"));
        CourierFieldFilters.licensePlateField(licensePlateField, msg -> showMessage(msg, "error"));

        BooleanBinding blocked = Bindings.createBooleanBinding(this::isSubmissionBlocked,
                phoneField.textProperty(),
                identityNumberField.textProperty(),
                licensePlateField.textProperty(),
                vehicleTypeComboBox.valueProperty());
        registerButton.disableProperty().bind(blocked);

        phoneField.textProperty().addListener((o, a, b) -> refreshValidationMessage());
        identityNumberField.textProperty().addListener((o, a, b) -> refreshValidationMessage());
        licensePlateField.textProperty().addListener((o, a, b) -> refreshValidationMessage());

        licensePlateField.setDisable(true);
        licensePlateLabel.setText(PLATE_LABEL);
        vehicleTypeComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            boolean needsPlate = newValue != null && newValue.requiresLicensePlate();
            licensePlateField.setDisable(!needsPlate);
            licensePlateLabel.setText(needsPlate ? PLATE_LABEL_REQUIRED : PLATE_LABEL);
            if (!needsPlate) {
                licensePlateField.clear();
            }
            refreshValidationMessage();
        });
    }

    private boolean isSubmissionBlocked() {
        VehicleType vehicle = vehicleTypeComboBox.getValue();
        if (vehicle == null || isEmpty(identityNumberField) || isEmpty(phoneField)) {
            return true;
        }
        if (vehicle.requiresLicensePlate() && isEmpty(licensePlateField)) {
            return true;
        }
        return firstValidationError() != null;
    }

    /** First validation error among the filled fields, or null when there is none. */
    private String firstValidationError() {
        try {
            if (!isEmpty(phoneField)) {
                CourierValidator.validatePhone(phoneField.getText());
            }
            if (!isEmpty(identityNumberField)) {
                CourierValidator.validateIdentityNumber(identityNumberField.getText());
            }
            VehicleType vehicle = vehicleTypeComboBox.getValue();
            if (vehicle != null && vehicle.requiresLicensePlate() && !isEmpty(licensePlateField)) {
                CourierValidator.validateLicensePlate(licensePlateField.getText());
            }
            return null;
        } catch (DomainException e) {
            return e.getMessage();
        }
    }

    private void refreshValidationMessage() {
        String error = firstValidationError();
        if (error != null) {
            showMessage(error, "error");
        } else if (messageLabel.getStyleClass().contains("error")) {
            messageLabel.setText("");
        }
    }

    private static boolean isEmpty(TextField field) {
        return field.getText() == null || field.getText().isBlank();
    }

    @FXML
    void onRegister() {
        String error = firstValidationError();
        if (user == null || error != null || isSubmissionBlocked()) {
            showMessage(error != null ? error : "Complete todos los campos obligatorios (*).", "error");
            return;
        }

        BecomeCourierCommand command = new BecomeCourierCommand(
                user.id(),
                user.role(),
                user.firstName(),
                user.lastName(),
                phoneField.getText(),
                identityNumberField.getText(),
                vehicleTypeComboBox.getValue(),
                optionalText(licensePlateField));

        form.setDisable(true);
        messageLabel.setText("");
        BackgroundTasks.run(
                () -> becomeCourierUseCase.execute(command),
                courierId -> {
                    // Refreshing the session updates the role shown in the main window.
                    userSession.setCurrentUser(new AuthenticatedUser(
                            user.id(), user.firstName(), user.lastName(), user.email(), COURIER_ROLE));
                },
                failure -> {
                    showMessage(ErrorMessages.of(failure, "register as a courier"), "error");
                    form.setDisable(false);
                });
    }

    private void showMessage(String text, String styleClass) {
        messageLabel.getStyleClass().removeAll("success", "error");
        messageLabel.getStyleClass().add(styleClass);
        messageLabel.setText(text);
    }
}
