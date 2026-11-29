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
import org.jala.edu.core.domain.exception.DomainException;
import org.jala.edu.core.infrastructure.ui.BackgroundTasks;
import org.jala.edu.core.infrastructure.ui.ErrorMessages;
import org.jala.edu.core.infrastructure.ui.Navigator;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.UpdateCourierCommand;
import org.jala.edu.delivery.application.usecase.UpdateCourierUseCase;
import org.jala.edu.delivery.domain.courier.CourierId;
import org.jala.edu.delivery.domain.courier.CourierValidator;
import org.jala.edu.delivery.domain.courier.VehicleType;
import org.springframework.stereotype.Component;

/**
 * Edición de un repartidor: solo se pueden modificar teléfono, tipo de vehículo y patente.
 * ID, apellido, nombre y número de identidad se muestran como referencia (no editables).
 * Las validaciones son las mismas que en el registro.
 */
@Component
public class EditCourierController {

    private static final String PLATE_LABEL = "Patente";
    private static final String PLATE_LABEL_REQUIRED = "Patente *";

    private final UpdateCourierUseCase updateCourierUseCase;
    private final CourierRepositoryPort repositoryPort;
    private final Navigator navigator;

    @FXML private GridPane form;
    @FXML private TextField courierIdField;
    @FXML private TextField lastNameField;
    @FXML private TextField firstNameField;
    @FXML private TextField phoneField;
    @FXML private TextField identityNumberField;
    @FXML private ComboBox<VehicleType> vehicleTypeComboBox;
    @FXML private Label licensePlateLabel;
    @FXML private TextField licensePlateField;
    @FXML private Button saveButton;
    @FXML private Label messageLabel;

    public EditCourierController(UpdateCourierUseCase updateCourierUseCase, CourierRepositoryPort repositoryPort,
                                 Navigator navigator) {
        this.updateCourierUseCase = updateCourierUseCase;
        this.repositoryPort = repositoryPort;
        this.navigator = navigator;
    }

    @FXML
    void initialize() {
        vehicleTypeComboBox.getItems().setAll(VehicleType.values());

        // Mismos filtros de escritura que en el registro (solo los campos editables).
        CourierFieldFilters.phoneField(phoneField, msg -> showMessage(msg, "error"));
        CourierFieldFilters.licensePlateField(licensePlateField, msg -> showMessage(msg, "error"));

        // Guardar queda deshabilitado mientras falte un obligatorio o haya un error de validación.
        BooleanBinding blocked = Bindings.createBooleanBinding(this::isSubmissionBlocked,
                phoneField.textProperty(),
                licensePlateField.textProperty(),
                vehicleTypeComboBox.valueProperty());
        saveButton.disableProperty().bind(blocked);

        // Muestra el primer error de validación activo (los campos vacíos no se marcan como error).
        phoneField.textProperty().addListener((o, a, b) -> refreshValidationMessage());
        licensePlateField.textProperty().addListener((o, a, b) -> refreshValidationMessage());

        licensePlateField.setDisable(true);
        licensePlateLabel.setText(PLATE_LABEL);
        vehicleTypeComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            boolean needsPlate = newValue != null && newValue.requiresLicensePlate();
            licensePlateField.setDisable(!needsPlate);
            // El asterisco aparece solo cuando la patente es obligatoria (Motorcycle y Car)
            licensePlateLabel.setText(needsPlate ? PLATE_LABEL_REQUIRED : PLATE_LABEL);
            if (!needsPlate) {
                licensePlateField.clear();
            }
            refreshValidationMessage();
        });

        loadCourierData();
    }

    private void loadCourierData() {
        String courierIdStr = System.getProperty("courier_to_edit");
        if (courierIdStr != null) {
            repositoryPort.findById(CourierId.of(courierIdStr)).ifPresent(courier -> {
                courierIdField.setText(courier.getId().toString());
                String fullName = courier.getFullName() == null ? "" : courier.getFullName().strip();
                int lastSpace = fullName.lastIndexOf(' ');
                firstNameField.setText(lastSpace > 0 ? fullName.substring(0, lastSpace) : fullName);
                lastNameField.setText(lastSpace > 0 ? fullName.substring(lastSpace + 1) : "");
                identityNumberField.setText(courier.getIdentityNumber());
                // El teléfono actual queda precargado: se puede dejar como está o modificar.
                phoneField.setText(courier.getPhone());
                vehicleTypeComboBox.setValue(courier.getVehicleType());
                licensePlateField.setText(courier.getLicensePlate());
            });
        }
    }

    /** true si falta un campo obligatorio o algún valor no pasa su validación. */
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
        if (error != null || isSubmissionBlocked()) {
            showMessage(error != null ? error : "Complete todos los campos obligatorios (*).", "error");
            return;
        }

        UpdateCourierCommand command = new UpdateCourierCommand(
                courierIdField.getText(),
                phoneField.getText(),
                vehicleTypeComboBox.getValue(),
                optionalText(licensePlateField)
        );

        form.setDisable(true);
        messageLabel.setText("");

        BackgroundTasks.run(
                () -> updateCourierUseCase.execute(command),
                updatedCourier -> {
                    showMessage("Repartidor actualizado correctamente.", "success");
                    form.setDisable(false);
                },
                failure -> {
                    showMessage(ErrorMessages.of(failure, "actualizar al repartidor"), "error");
                    form.setDisable(false);
                });
    }

    @FXML
    void onCancel() {
        System.clearProperty("courier_to_edit");
        navigator.show(org.jala.edu.delivery.infrastructure.config.DeliveryUiConfiguration.LIST_COURIERS_VIEW);
    }

    private void showMessage(String text, String styleClass) {
        messageLabel.getStyleClass().removeAll("success", "error");
        messageLabel.getStyleClass().add(styleClass);
        messageLabel.setText(text);
    }
}
