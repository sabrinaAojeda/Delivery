package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import lombok.RequiredArgsConstructor;
import org.jala.edu.core.infrastructure.ui.Navigator;
import org.jala.edu.delivery.application.port.CourierRepositoryPort;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.application.port.out.OrderDetailsRepositoryPort;
import org.jala.edu.delivery.application.usecase.MarkAsDeliveredUseCase;
import org.jala.edu.delivery.application.usecase.MarkAsPickedUpUseCase;
import org.jala.edu.delivery.domain.courier.Courier;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DeliveryMainController {

  private final Navigator navigator;
  private final DeliveryAssignmentRepositoryPort assignmentPort;
  private final MarkAsPickedUpUseCase markAsPickedUpUseCase;
  private final MarkAsDeliveredUseCase markAsDeliveredUseCase;
  @Qualifier("courierPersistenceAdapter")
  private final CourierRepositoryPort courierPort;
  private final OrderDetailsRepositoryPort orderDetailsPort;

  private String currentCourierId;

  @FXML private Button btnAcceptOrder;
  @FXML private Button btnMarkPickedUp;
  @FXML private Button btnMarkDelivered;
  @FXML private TextField txtConfirmationCode;
  @FXML private Label lblActiveOrder;
  @FXML private Label lblActiveAddress;

  @FXML
  public void initialize() {
    loadActiveDelivery();
  }

  private void loadActiveDelivery() {
    Optional<DeliveryAssignment> active = Optional.empty();
    currentCourierId = null;

    for (Courier c : courierPort.findAll()) {
      active = assignmentPort.findActiveByCourierId(c.getId().toString());
      if (active.isPresent()) {
        currentCourierId = c.getId().toString();
        break;
      }
    }

    if (active.isPresent()) {
      DeliveryAssignment d = active.get();
      btnAcceptOrder.setDisable(true);
      txtConfirmationCode.setDisable(true);
      txtConfirmationCode.clear();

      String addressText = "Direcci\u00f3n no disponible";
      Optional<OrderAddressDetails> details = orderDetailsPort.findAddressDetailsByOrderId(d.getOrderId());
      if (details.isPresent()) {
        if ("ASSIGNED".equals(d.getCurrentStatus())) {
          String merchantAddr = details.get().merchantAddress() != null
              ? details.get().merchantAddress() : "No registrada";
          addressText = "Dir. Retiro: " + merchantAddr;
        } else if ("PICKED_UP".equals(d.getCurrentStatus())) {
          String customerAddr = details.get().customerAddress() != null
              ? details.get().customerAddress() : "No registrada";
          addressText = "Dir. Entrega: " + customerAddr;
        }
      }
      lblActiveAddress.setText(addressText);

      if ("ASSIGNED".equals(d.getCurrentStatus())) {
        lblActiveOrder.setText("Viaje Activo: Pedido " + d.getOrderId());
        btnMarkPickedUp.setVisible(true);
        btnMarkPickedUp.setDisable(false);
        btnMarkPickedUp.setText("Marcar como Retirado");
        btnMarkDelivered.setVisible(false);

      } else if ("PICKED_UP".equals(d.getCurrentStatus())) {
        String simulatedCode = d.getConfirmationCode();
        lblActiveOrder.setText("Viaje Activo: " + d.getOrderId() + " | C\u00d3DIGO: " + simulatedCode);
        btnMarkPickedUp.setVisible(true);
        btnMarkPickedUp.setDisable(true);
        btnMarkPickedUp.setText("Pedido en Camino");
        btnMarkDelivered.setVisible(true);
        btnMarkDelivered.setDisable(false);
        txtConfirmationCode.setDisable(false);
      }

    } else {
      lblActiveOrder.setText("No tienes viajes activos.");
      lblActiveAddress.setText("");
      btnMarkPickedUp.setVisible(false);
      btnMarkDelivered.setVisible(false);
      btnAcceptOrder.setDisable(false);
    }
  }

  @FXML
  public void onMarkAsPickedUp() {
    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
        "\u00bfConfirmas que ya tienes el pedido f\u00edsicamente?", ButtonType.YES, ButtonType.NO);
    confirm.showAndWait().ifPresent(response -> {
      if (response == ButtonType.YES) {
        try {
          markAsPickedUpUseCase.execute(currentCourierId);
          showAlert(Alert.AlertType.INFORMATION, "\u00c9xito", "Pedido marcado como retirado.");
          loadActiveDelivery();
        } catch (Exception e) {
          showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
      }
    });
  }

  @FXML
  public void onMarkAsDelivered() {
    String code = txtConfirmationCode.getText();
    if (code == null || code.isBlank()) {
      showAlert(Alert.AlertType.WARNING, "Atenci\u00f3n", "Debes ingresar el c\u00f3digo de confirmaci\u00f3n.");
      return;
    }

    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
        "\u00bfConfirmas que el cliente recibi\u00f3 el pedido?", ButtonType.YES, ButtonType.NO);
    confirm.showAndWait().ifPresent(response -> {
      if (response == ButtonType.YES) {
        try {
          markAsDeliveredUseCase.execute(currentCourierId, code);
          showAlert(Alert.AlertType.INFORMATION, "\u00c9xito", "Pedido entregado.");
          loadActiveDelivery();
        } catch (Exception e) {
          showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
      }
    });
  }

  @FXML
  public void onGoToAcceptOrder() {
    navigator.show(DeliveryViews.ACCEPT_ORDER);
  }

  @FXML
  public void onRegisterCourier() {
    navigator.show(DeliveryViews.REGISTER_COURIER);
  }

  private void showAlert(Alert.AlertType type, String title, String content) {
    Alert alert = new Alert(type);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(content);
    alert.showAndWait();
  }
}
