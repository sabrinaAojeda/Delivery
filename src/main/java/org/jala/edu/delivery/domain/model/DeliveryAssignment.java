package org.jala.edu.delivery.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Getter
@Setter
public class DeliveryAssignment {
    private String id;
    private String orderId;
    private String courierId;
    private String currentStatus;
    private LocalDateTime assignedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime completedAt;
    private String rejectionReason;
    private LocalDateTime rejectedAt;
    private String confirmationCode;
    private int failedAttempts;

    public DeliveryAssignment(String orderId, String courierId) {
        this.id = UUID.randomUUID().toString();
        this.orderId = orderId;
        this.courierId = courierId;
        this.currentStatus = "ASSIGNED";
        this.assignedAt = LocalDateTime.now();
        this.confirmationCode = String.valueOf(1000 + new Random().nextInt(9000));
        this.failedAttempts = 0;
    }

    public void accept() {
        if (!"ASSIGNED".equals(currentStatus) || acceptedAt != null) {
            throw new IllegalStateException("La asignaci\u00f3n ya fue aceptada o no est\u00e1 disponible para aceptar.");
        }
        this.acceptedAt = LocalDateTime.now();
    }

    public void reject(String reason) {
        if (!"ASSIGNED".equals(currentStatus)) {
            throw new IllegalStateException("Solo se pueden rechazar pedidos en estado ASIGNADO.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de rechazo es obligatorio.");
        }
        this.currentStatus = "CANCELLED";
        this.rejectionReason = reason;
        this.rejectedAt = LocalDateTime.now();
    }

    public void markAsPickedUp() {
        if (!"ASSIGNED".equals(currentStatus) || acceptedAt == null) {
            throw new IllegalStateException("El pedido debe estar aceptado antes de marcarlo como retirado.");
        }
        this.currentStatus = "PICKED_UP";
        this.pickedUpAt = LocalDateTime.now();
    }

    public void validateCode(String code) {
        if (this.failedAttempts >= 3) {
            throw new IllegalStateException("Superaste los 3 intentos permitidos. Contacta a soporte.");
        }
        if (code == null || !code.equals(this.confirmationCode)) {
            this.failedAttempts++;
            throw new IllegalArgumentException("C\u00f3digo incorrecto. Intento " + this.failedAttempts + " de 3.");
        }
    }

    public void markAsDelivered() {
        if (!"PICKED_UP".equals(currentStatus)) {
            throw new IllegalStateException("El pedido debe estar retirado antes de marcarlo como entregado.");
        }
        this.currentStatus = "DELIVERED";
        this.completedAt = LocalDateTime.now();
    }
}
