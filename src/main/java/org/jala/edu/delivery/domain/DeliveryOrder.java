package org.jala.edu.delivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;

public record DeliveryOrder(
        String orderId,
        String status,
        BigDecimal commissionAmount,
        String repartidorId,
        LocalDateTime deliveredAt,
        PaymentStatus paymentStatus,
        BigDecimal baseFare,
        BigDecimal tipsAmount,
        BigDecimal attendanceBonus
) {

    public static final String DELIVERED_STATUS = "Pedido entregado";
    public static final String DELIVERED_CODE = "DELIVERED";

    public DeliveryOrder(
            String orderId,
            String status,
            BigDecimal commissionAmount,
            String repartidorId
    ) {
        this(orderId, status, commissionAmount, repartidorId, null, PaymentStatus.PAID,
                commissionAmount, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public DeliveryOrder(
            String orderId,
            String status,
            BigDecimal commissionAmount,
            String repartidorId,
            LocalDateTime deliveredAt
    ) {
        this(orderId, status, commissionAmount, repartidorId, deliveredAt, PaymentStatus.PAID,
                commissionAmount, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public DeliveryOrder(
            String orderId,
            String status,
            BigDecimal commissionAmount,
            String repartidorId,
            LocalDateTime deliveredAt,
            PaymentStatus paymentStatus
    ) {
        this(orderId, status, commissionAmount, repartidorId, deliveredAt, paymentStatus,
                commissionAmount, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public DeliveryOrder {
        Objects.requireNonNull(orderId, "El ID del pedido no puede ser nulo.");
        Objects.requireNonNull(status, "El estado del pedido no puede ser nulo.");
        Objects.requireNonNull(commissionAmount, "El monto de la comisión no puede ser nulo.");
        Objects.requireNonNull(repartidorId, "El ID del repartidor no puede ser nulo.");

        if (commissionAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El monto de la comisión no puede ser negativo.");
        }

        paymentStatus = (paymentStatus != null) ? paymentStatus : PaymentStatus.PAID;
        baseFare = (baseFare != null ? baseFare : commissionAmount).setScale(2, RoundingMode.HALF_UP);
        tipsAmount = (tipsAmount != null ? tipsAmount : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        attendanceBonus = (attendanceBonus != null ? attendanceBonus : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        if (baseFare.compareTo(BigDecimal.ZERO) < 0
                || tipsAmount.compareTo(BigDecimal.ZERO) < 0
                || attendanceBonus.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los montos del desglose no pueden ser negativos.");
        }
    }

    public boolean isDelivered() {
        return DELIVERED_STATUS.equals(this.status) || DELIVERED_CODE.equalsIgnoreCase(this.status);
    }

    public boolean isPaid() {
        return this.paymentStatus == PaymentStatus.PAID;
    }

    public boolean isDeliveredWithin(DateRange dateRange) {
        Objects.requireNonNull(dateRange, "El rango de fechas no puede ser nulo.");
        return isDelivered() && dateRange.contains(this.deliveredAt);
    }

    public CommissionBreakdown toBreakdown() {
        return CommissionBreakdown.of(orderId, status, baseFare, tipsAmount, attendanceBonus);
    }
}
