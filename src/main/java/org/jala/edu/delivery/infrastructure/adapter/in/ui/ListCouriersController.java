package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.jala.edu.core.infrastructure.ui.Navigator;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.core.infrastructure.ui.BackgroundTasks;
import org.jala.edu.core.infrastructure.ui.ErrorMessages;
import org.jala.edu.delivery.application.usecase.ChangeCourierAvailabilityUseCase;
import org.jala.edu.delivery.application.usecase.DeactivateCourierUseCase;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.geometry.Side;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Component
public class ListCouriersController {

    private final CourierRepositoryPort repositoryPort;
    private final Navigator navigator;
    private final ChangeCourierAvailabilityUseCase changeAvailabilityUseCase;
    private final DeactivateCourierUseCase deactivateUseCase;

    @FXML private TableView<Courier> couriersTable;
    @FXML private TableColumn<Courier, String> colName;
    @FXML private TableColumn<Courier, String> colVehicle;
    @FXML private TableColumn<Courier, String> colPlate;
    @FXML private TableColumn<Courier, AvailabilityStatus> colStatus;
    @FXML private TableColumn<Courier, Void> colActions;

    public ListCouriersController(CourierRepositoryPort repositoryPort, Navigator navigator,
                                  ChangeCourierAvailabilityUseCase changeAvailabilityUseCase,
                                  DeactivateCourierUseCase deactivateUseCase) {
        this.deactivateUseCase = deactivateUseCase;
        this.repositoryPort = repositoryPort;
        this.navigator = navigator;
        this.changeAvailabilityUseCase = changeAvailabilityUseCase;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.setTitle("Error");
        alert.show();
    }

    private void confirmAndDeactivate(Courier courier) {
        if (courier.getAvailabilityStatus() == AvailabilityStatus.BUSY) {
            showError("No se puede dar de baja: el repartidor tiene un pedido asignado.");
            return;
        }
        String name = courier.getFullName() == null ? courier.getId().toString() : courier.getFullName();
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Dar de baja al repartidor " + name + "?", javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Confirmar baja");
        confirm.showAndWait().ifPresent(answer -> {
            if (answer == javafx.scene.control.ButtonType.YES) {
                BackgroundTasks.run(
                        () -> deactivateUseCase.execute(courier.getId().toString()),
                        updated -> couriersTable.getItems().remove(courier),
                        error -> showError(ErrorMessages.of(error, "dar de baja al repartidor")));
            }
        });
    }

    private void changeStatus(Courier courier, AvailabilityStatus target) {
        BackgroundTasks.run(
                () -> changeAvailabilityUseCase.execute(courier.getId().toString(), target),
                updated -> {
                    int idx = couriersTable.getItems().indexOf(courier);
                    if (idx >= 0) {
                        couriersTable.getItems().set(idx, updated);
                    }
                },
                error -> showError(ErrorMessages.of(error, "cambiar el estado del repartidor")));
    }

    // Celda de estado: al hacer clic despliega la opción para alternar AVAILABLE/OFFLINE.
    private class StatusCell extends TableCell<Courier, AvailabilityStatus> {
        private final Button statusBtn = new Button();

        StatusCell() {
            statusBtn.setStyle("-fx-background-color: transparent; -fx-padding: 0; -fx-cursor: hand;");
            statusBtn.setOnAction(event -> {
                Courier courier = getTableView().getItems().get(getIndex());
                AvailabilityStatus current = courier.getAvailabilityStatus();
                if (current == AvailabilityStatus.BUSY) {
                    showError("No se puede cambiar el estado: el repartidor tiene un pedido asignado.");
                    return;
                }
                AvailabilityStatus target = current == AvailabilityStatus.OFFLINE
                        ? AvailabilityStatus.AVAILABLE : AvailabilityStatus.OFFLINE;
                MenuItem item = new MenuItem(target == AvailabilityStatus.AVAILABLE
                        ? "Cambiar a AVAILABLE (recibir pedidos)" : "Cambiar a OFFLINE");
                item.setOnAction(e -> changeStatus(courier, target));
                ContextMenu menu = new ContextMenu(item);
                menu.show(statusBtn, Side.BOTTOM, 0, 0);
            });
        }

        @Override
        protected void updateItem(AvailabilityStatus status, boolean empty) {
            super.updateItem(status, empty);
            if (empty || status == null) {
                setGraphic(null);
            } else {
                statusBtn.setText(status.name() + " ▾");
                setGraphic(statusBtn);
            }
        }
    }

    @FXML
    public void initialize() {
        colName.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().getFullName() == null || cell.getValue().getFullName().isBlank()
                        ? "(sin nombre)" : cell.getValue().getFullName()));
        colVehicle.setCellValueFactory(new PropertyValueFactory<>("vehicleType"));
        colPlate.setCellValueFactory(new PropertyValueFactory<>("licensePlate"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("availabilityStatus"));
        colStatus.setCellFactory(param -> new StatusCell());

        colActions.setCellFactory(param -> new javafx.scene.control.TableCell<>() {
            private final javafx.scene.control.Button editBtn = new javafx.scene.control.Button("Editar");
            private final javafx.scene.control.Button deleteBtn = new javafx.scene.control.Button("Eliminar");
            private final javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(6, editBtn, deleteBtn);
            {
                deleteBtn.setOnAction(event -> {
                    Courier courier = getTableView().getItems().get(getIndex());
                    confirmAndDeactivate(courier);
                });
                editBtn.setOnAction(event -> {
                    Courier courier = getTableView().getItems().get(getIndex());
                    System.setProperty("courier_to_edit", courier.getId().toString());
                    navigator.show("/org/jala/edu/delivery/infrastructure/adapter/in/ui/edit-courier.fxml");
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(box);
                }
            }
        });

        // Recuperar y mostrar todos los repartidores
        List<Courier> couriers = StreamSupport.stream(repositoryPort.findAll().spliterator(), false)
                .filter(Courier::isActive)
                .collect(Collectors.toList());
        couriersTable.setItems(FXCollections.observableArrayList(couriers));
    }
}
