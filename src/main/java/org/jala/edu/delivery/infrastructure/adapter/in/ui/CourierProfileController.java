package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import static org.jala.edu.core.infrastructure.ui.FormBindings.optionalText;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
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
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.UpdateCourierCommand;
import org.jala.edu.delivery.application.usecase.ChangeCourierAvailabilityUseCase;
import org.jala.edu.delivery.application.usecase.ResignAsCourierUseCase;
import org.jala.edu.delivery.application.usecase.UpdateCourierUseCase;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.courier.CourierValidator;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * Perfil del repartidor con sesión iniciada ({@code courier-profile.fxml}).
 * Muestra sus datos, permite actualizar los mismos que permite la edición (teléfono, vehículo y
 * patente, con las mismas validaciones), alternar entre disponible / no disponible y darse de baja.
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
@RequiredArgsConstructor
public class CourierProfileController {

    private static final String COURIER_ROLE = "COURIER";
    private static final String PLATE_LABEL = "Patente";
    private static final String PLATE_LABEL_REQUIRED = "Patente *";

    private final UserSession userSession;
    private final CourierRepositoryPort courierRepository;
    private final UpdateCourierUseCase updateCourierUseCase;
    private final ChangeCourierAvailabilityUseCase changeAvailabilityUseCase;
    private final ResignAsCourierUseCase resignUseCase;

    @FXML private Label fullNameLabel;
    @FXML private Label identityNumberLabel;
    @FXML private Label statusLabel;
    @FXML private GridPane form;
    @FXML private TextField phoneField;
    @FXML private ComboBox<VehicleType> vehicleTypeComboBox;
    @FXML private Label licensePlateLabel;
    @FXML private TextField licensePlateField;
    @FXML private Button saveButton;
    @FXML private Button toggleStatusButton;
    @FXML private Button deactivateButton;
    @FXML private Label messageLabel;

    private Courier courier;
    private AuthenticatedUser user;

    @FXML
    void initialize() {
        user = userSession.getCurrentUser()
                .filter(u -> COURIER_ROLE.equals(u.role()))
                .orElse(null);
        if (user == null) {
            disableAll("Solo los repartidores tienen perfil de repartidor.");
            return;
        }
        courier = courierRepository.findByUserId(user.id().toString()).orElse(null);
        if (courier == null) {
            disableAll("No se encontró tu perfil de repartidor.");
            return;
        }
        if (!courier.isActive()) {
            disableAll("Tu cuenta de repartidor está dada de baja.");
            return;
        }

        vehicleTypeComboBox.getItems().setAll(VehicleType.values());

        // Mismos filtros y validaciones que la edición de repartidor.
        CourierFieldFilters.phoneField(phoneField, msg -> showMessage(msg, "error"));
        CourierFieldFilters.licensePlateField(licensePlateField, msg -> showMessage(msg, "error"));

        BooleanBinding blocked = Bindings.createBooleanBinding(this::isSubmissionBlocked,
                phoneField.textProperty(),
                licensePlateField.textProperty(),
                vehicleTypeComboBox.valueProperty());
        saveButton.disableProperty().bind(blocked);

        phoneField.textProperty().addListener((o, a, b) -> refreshValidationMessage());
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

        showCourier();
    }

    /** Carga en pantalla los datos actuales del repartidor. */
    private void showCourier() {
        fullNameLabel.setText(courier.getFullName() == null ? "" : courier.getFullName());
        identityNumberLabel.setText(courier.getIdentityNumber() == null ? "" : courier.getIdentityNumber());
        phoneField.setText(courier.getPhone());
        vehicleTypeComboBox.setValue(courier.getVehicleType());
        licensePlateField.setText(courier.getLicensePlate());
        refreshStatus();
    }

    private void refreshStatus() {
        AvailabilityStatus status = courier.getAvailabilityStatus();
        switch (status) {
            case AVAILABLE -> {
                statusLabel.setText("Disponible");
                toggleStatusButton.setText("Pasar a No disponible");
            }
            case OFFLINE -> {
                statusLabel.setText("No disponible");
                toggleStatusButton.setText("Pasar a Disponible");
            }
            default -> {
                statusLabel.setText("Ocupado (pedido asignado)");
                toggleStatusButton.setText("Cambiar estado");
            }
        }
        boolean busy = status == AvailabilityStatus.BUSY;
        toggleStatusButton.setDisable(busy);
        deactivateButton.setDisable(busy);
    }

    private boolean isSubmissionBlocked() {
        VehicleType vehicle = vehicleTypeComboBox.getValue();
        if (vehicle == null || isEmpty(phoneField)) {
            return true;
        }
        if (vehicle.requiresLicensePlate() && isEmpty(licensePlateField)) {
            return true;
        }
        return firstValidationError() != null;
    }

    /** Primer error de validación entre los campos con contenido, o null si no hay ninguno. */
    private String firstValidationError() {
        try {
            if (!isEmpty(phoneField)) {
                CourierValidator.validatePhone(phoneField.getText());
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
    void onSave() {
        String error = firstValidationError();
        if (courier == null || error != null || isSubmissionBlocked()) {
            showMessage(error != null ? error : "Complete todos los campos obligatorios (*).", "error");
            return;
        }

        UpdateCourierCommand command = new UpdateCourierCommand(
                courier.getId().toString(),
                phoneField.getText(),
                vehicleTypeComboBox.getValue(),
                optionalText(licensePlateField));

        form.setDisable(true);
        messageLabel.setText("");
        BackgroundTasks.run(
                () -> updateCourierUseCase.execute(command),
                updated -> {
                    courier = updated;
                    showMessage("Datos actualizados correctamente.", "success");
                    form.setDisable(false);
                },
                failure -> {
                    showMessage(ErrorMessages.of(failure, "actualizar tus datos"), "error");
                    form.setDisable(false);
                });
    }

    @FXML
    void onToggleStatus() {
        if (courier == null) {
            return;
        }
        AvailabilityStatus target = courier.getAvailabilityStatus() == AvailabilityStatus.AVAILABLE
                ? AvailabilityStatus.OFFLINE : AvailabilityStatus.AVAILABLE;
        messageLabel.setText("");
        BackgroundTasks.run(
                () -> changeAvailabilityUseCase.execute(courier.getId().toString(), target),
                updated -> {
                    courier = updated;
                    refreshStatus();
                    showMessage(target == AvailabilityStatus.AVAILABLE
                            ? "Ahora estás disponible para recibir pedidos."
                            : "Ahora estás no disponible.", "success");
                },
                failure -> showMessage(ErrorMessages.of(failure, "cambiar tu estado"), "error"));
    }

    @FXML
    void onDeactivate() {
        if (courier == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que querés darte de baja como repartidor?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Confirmar baja");
        confirm.showAndWait().ifPresent(answer -> {
            if (answer == ButtonType.YES) {
                BackgroundTasks.run(
                        () -> {
                            resignUseCase.execute(user.id(), courier.getId().toString());
                            return null;
                        },
                        ignored -> {
                            // Al refrescar la sesión el rol pasa a CUSTOMER en la ventana principal.
                            userSession.setCurrentUser(new AuthenticatedUser(
                                    user.id(), user.firstName(), user.lastName(), user.email(), "CUSTOMER"));
                            disableAll("Te diste de baja como repartidor. Ahora tu rol es cliente.");
                        },
                        failure -> showMessage(ErrorMessages.of(failure, "darte de baja"), "error"));
            }
        });
    }

    private void disableAll(String message) {
        form.setDisable(true);
        saveButton.disableProperty().unbind();
        saveButton.setDisable(true);
        toggleStatusButton.setDisable(true);
        deactivateButton.setDisable(true);
        showMessage(message, "error");
    }

    private void showMessage(String text, String styleClass) {
        messageLabel.getStyleClass().removeAll("success", "error");
        messageLabel.getStyleClass().add(styleClass);
        messageLabel.setText(text);
    }
}
