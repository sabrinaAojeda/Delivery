package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.Duration;
import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.NotFoundException;
import org.jala.edu.core.infrastructure.ui.Navigator;
import org.jala.edu.delivery.application.dto.AssignedOrderAddressQuery;
import org.jala.edu.delivery.application.usecase.AcceptAssignedOrderUseCase;
import org.jala.edu.delivery.application.usecase.AcceptOrderUseCase;
import org.jala.edu.delivery.application.usecase.GetAssignedOrderAddressesUseCase;
import org.jala.edu.delivery.application.usecase.GetPendingOrderNotificationUseCase;
import org.jala.edu.delivery.application.usecase.RejectAssignedOrderUseCase;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import org.jala.edu.delivery.domain.model.OrderAssignedNotification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class AcceptOrderController {

  private final AcceptOrderUseCase acceptOrderUseCase;
  private final AcceptAssignedOrderUseCase acceptAssignedOrderUseCase;
  private final GetAssignedOrderAddressesUseCase getAssignedOrderAddressesUseCase;
  private final GetPendingOrderNotificationUseCase getPendingOrderNotificationUseCase;
  private final RejectAssignedOrderUseCase rejectAssignedOrderUseCase;
  private final Navigator navigator;

  @FXML private TableView<MockOrder> ordersTable;
  @FXML private TableColumn<MockOrder, String> orderIdCol;
  @FXML private TableColumn<MockOrder, String> merchantAddressCol;
  @FXML private TableColumn<MockOrder, String> customerAddressCol;
  @FXML private TableColumn<MockOrder, String> statusCol;
  @FXML private ComboBox<String> rejectReasonComboBox;

  private String currentCourierId;
  private String lastNotificationKey;
  private Timeline notificationPollingTimeline;

  public AcceptOrderController(AcceptOrderUseCase acceptOrderUseCase,
                               AcceptAssignedOrderUseCase acceptAssignedOrderUseCase,
                               GetAssignedOrderAddressesUseCase getAssignedOrderAddressesUseCase,
                               GetPendingOrderNotificationUseCase getPendingOrderNotificationUseCase,
                               RejectAssignedOrderUseCase rejectAssignedOrderUseCase,
                               Navigator navigator) {
    this.acceptOrderUseCase = acceptOrderUseCase;
    this.acceptAssignedOrderUseCase = acceptAssignedOrderUseCase;
    this.getAssignedOrderAddressesUseCase = getAssignedOrderAddressesUseCase;
    this.getPendingOrderNotificationUseCase = getPendingOrderNotificationUseCase;
    this.rejectAssignedOrderUseCase = rejectAssignedOrderUseCase;
    this.navigator = navigator;
  }

  @FXML
  public void initialize() {
    orderIdCol.setCellValueFactory(cellData -> cellData.getValue().orderIdProperty());
    merchantAddressCol.setCellValueFactory(cellData -> cellData.getValue().merchantAddressProperty());
    customerAddressCol.setCellValueFactory(cellData -> cellData.getValue().customerAddressProperty());
    statusCol.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

    currentCourierId = acceptOrderUseCase.getAllCouriers().stream()
        .filter(Courier::isActive)
        .map(courier -> courier.getId().toString())
        .findFirst()
        .orElse(null);
    ordersTable.setItems(FXCollections.observableArrayList());
    actualizarEstadosDesdeBD();
    startNotificationPolling();
  }

  private void actualizarEstadosDesdeBD() {
    List<DeliveryAssignment> currentAssignments = acceptOrderUseCase.getAllAssignments();
    List<MockOrder> pendingOrders = new ArrayList<>();

    if (currentCourierId == null) {
      ordersTable.setItems(FXCollections.observableArrayList());
      return;
    }

    for (DeliveryAssignment assignment : currentAssignments) {
      if (!currentCourierId.equals(assignment.getCourierId())
          || !"ASSIGNED".equals(assignment.getCurrentStatus())
          || assignment.getAcceptedAt() != null) {
        continue;
      }

      String merchantAddress = "Dirección del comercio de origen no disponible";
      String customerAddress = "Dirección de entrega del cliente no disponible";
      try {
        OrderAddressDetails addresses = getAssignedOrderAddressesUseCase.execute(
            new AssignedOrderAddressQuery(assignment.getOrderId(), currentCourierId));
        merchantAddress = addressOrNotice(addresses.merchantAddress(), merchantAddress);
        customerAddress = addressOrNotice(addresses.customerAddress(), customerAddress);
      } catch (NotFoundException ignored) {
        continue;
      }
      pendingOrders.add(new MockOrder(
          assignment.getOrderId(), merchantAddress, customerAddress, "PENDIENTE"));
    }
    ordersTable.setItems(FXCollections.observableArrayList(pendingOrders));
  }

  private String addressOrNotice(String address, String unavailableNotice) {
    return address == null || address.isBlank() ? unavailableNotice : address;
  }

  private void startNotificationPolling() {
    if (currentCourierId == null) {
      return;
    }
    notificationPollingTimeline = new Timeline(
        new KeyFrame(Duration.seconds(3), event -> checkForPendingNotification()));
    notificationPollingTimeline.setCycleCount(Timeline.INDEFINITE);
    notificationPollingTimeline.play();
    checkForPendingNotification();
  }

  private void checkForPendingNotification() {
    Optional<OrderAssignedNotification> notification =
        getPendingOrderNotificationUseCase.execute(currentCourierId);
    actualizarEstadosDesdeBD();
    if (notification.isEmpty()) {
      return;
    }

    OrderAssignedNotification pending = notification.orElseThrow();
    String notificationKey = pending.orderId() + ":" + pending.assignedAt();
    if (notificationKey.equals(lastNotificationKey)) {
      return;
    }
    lastNotificationKey = notificationKey;

    Alert alert = new Alert(Alert.AlertType.INFORMATION,
        "Solicitud pendiente para el pedido " + pending.orderId() + ".",
        new ButtonType("Ver solicitud"), ButtonType.CLOSE);
    alert.setTitle("Nuevo pedido asignado");
    alert.setHeaderText("Pedido pendiente de respuesta");
    Optional<ButtonType> response = alert.showAndWait();
    actualizarEstadosDesdeBD();
    if (response.filter(button -> "Ver solicitud".equals(button.getText())).isPresent()
        && ordersTable.getItems().stream().noneMatch(order -> pending.orderId().equals(order.getOrderId()))) {
      showAlert(Alert.AlertType.INFORMATION, "Solicitud no disponible",
          "El pedido dejó de estar disponible para responder.");
    }
  }

  @FXML
  public void onAcceptOrder() {
    MockOrder selected = ordersTable.getSelectionModel().getSelectedItem();
    if (selected == null) {
      showAlert(Alert.AlertType.WARNING, "Atenci\u00f3n", "Selecciona un pedido de la lista.");
      return;
    }

    if (currentCourierId == null) {
      showAlert(Alert.AlertType.ERROR, "Error", "No hay repartidores registrados.");
      return;
    }

    try {
      acceptAssignedOrderUseCase.execute(selected.getOrderId(), currentCourierId);
      actualizarEstadosDesdeBD();
      showAlert(Alert.AlertType.INFORMATION, "\u00c9xito", "Pedido aceptado.");
    } catch (ConflictException e) {
      showAlert(Alert.AlertType.ERROR, "Error de Negocio", e.getMessage());
    } catch (Exception e) {
      showAlert(Alert.AlertType.ERROR, "Error de Sistema", "No se pudo guardar. " + e.getMessage());
    }
  }

  @FXML
  public void onRejectOrder() {
    MockOrder selected = ordersTable.getSelectionModel().getSelectedItem();
    String reason = rejectReasonComboBox.getValue();

    if (selected == null) {
      showAlert(Alert.AlertType.WARNING, "Atenci\u00f3n", "Selecciona un pedido.");
      return;
    }
    if (reason == null) {
      showAlert(Alert.AlertType.WARNING, "Atenci\u00f3n", "Selecciona un motivo.");
      return;
    }

    if (currentCourierId == null) {
      return;
    }

    try {
      rejectAssignedOrderUseCase.execute(selected.getOrderId(), currentCourierId, reason);
      actualizarEstadosDesdeBD();
      showAlert(Alert.AlertType.INFORMATION, "\u00c9xito", "Pedido rechazado. Vuelve a la cola.");
    } catch (Exception e) {
      showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
    }
  }

  @FXML
  public void onGoBack() {
    if (notificationPollingTimeline != null) {
      notificationPollingTimeline.stop();
    }
    navigator.show(DeliveryViews.MAIN);
  }

  private void showAlert(Alert.AlertType type, String title, String content) {
    Alert alert = new Alert(type);
    alert.setTitle(title); alert.setHeaderText(null); alert.setContentText(content); alert.showAndWait();
  }

  public static class MockOrder {
    private final StringProperty orderId;
    private final StringProperty merchantAddress;
    private final StringProperty customerAddress;
    private final StringProperty status;

    public MockOrder(String orderId, String merchantAddress, String customerAddress, String status) {
      this.orderId = new SimpleStringProperty(orderId);
      this.merchantAddress = new SimpleStringProperty(merchantAddress);
      this.customerAddress = new SimpleStringProperty(customerAddress);
      this.status = new SimpleStringProperty(status);
    }

    public StringProperty orderIdProperty() { return orderId; }
    public StringProperty merchantAddressProperty() { return merchantAddress; }
    public StringProperty customerAddressProperty() { return customerAddress; }
    public StringProperty statusProperty() { return status; }
    public String getOrderId() { return orderId.get(); }
    public void setStatus(String status) { this.status.set(status); }
    public void setMerchantAddress(String address) { this.merchantAddress.set(address); }
    public void setCustomerAddress(String address) { this.customerAddress.set(address); }
  }
}
