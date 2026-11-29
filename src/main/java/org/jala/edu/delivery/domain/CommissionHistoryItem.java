package org.jala.edu.delivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;

public record CommissionHistoryItem(
        String orderId,
        LocalDateTime deliveredAt,
        BigDecimal commissionAmount,
        PaymentStatus paymentStatus,
        BigDecimal baseFare,
        BigDecimal tipsAmount,
        BigDecimal attendanceBonus
) {

    public CommissionHistoryItem(
            String orderId,
            LocalDateTime deliveredAt,
            BigDecimal commissionAmount,
            PaymentStatus paymentStatus
    ) {
        this(
                orderId,
                deliveredAt,
                commissionAmount,
                paymentStatus,
                commissionAmount,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }

    public CommissionHistoryItem {
        Objects.requireNonNull(orderId, "El ID del pedido no puede ser nulo.");
        Objects.requireNonNull(deliveredAt, "La fecha y hora de entrega no pueden ser nulas.");
        Objects.requireNonNull(commissionAmount, "El monto de la comisión no puede ser nulo.");
        Objects.requireNonNull(paymentStatus, "El estado de pago no puede ser nulo.");

        if (orderId.isBlank()) {
            throw new IllegalArgumentException("El ID del pedido no puede estar vacío.");
        }
        if (commissionAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El monto de la comisión no puede ser negativo.");
        }

        baseFare = (baseFare != null ? baseFare : commissionAmount).setScale(2, RoundingMode.HALF_UP);
        tipsAmount = (tipsAmount != null ? tipsAmount : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        attendanceBonus = (attendanceBonus != null ? attendanceBonus : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        if (baseFare.compareTo(BigDecimal.ZERO) < 0
                || tipsAmount.compareTo(BigDecimal.ZERO) < 0
                || attendanceBonus.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los montos del desglose no pueden ser negativos.");
        }
    }

    public String paymentStatusCode() {
        return paymentStatus.name();
    }

    public String paymentStatusLabel() {
        return paymentStatus.displayLabel();
    }

    public CommissionBreakdown toBreakdown() {
        return CommissionBreakdown.ofDelivered(orderId, baseFare, tipsAmount, attendanceBonus);
    }
}
