package org.jala.edu.delivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Objects;

public record CommissionBreakdown(
        String orderId,
        String status,
        BigDecimal baseFare,
        BigDecimal tipsAmount,
        BigDecimal attendanceBonus,
        BigDecimal totalAmount,
        BigDecimal baseFarePercentage,
        BigDecimal tipsPercentage,
        BigDecimal attendanceBonusPercentage
) {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal ZERO_SCALED = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    public CommissionBreakdown {
        Objects.requireNonNull(orderId, "El ID del pedido no puede ser nulo.");
        Objects.requireNonNull(status, "El estado del pedido no puede ser nulo.");
        Objects.requireNonNull(baseFare, "La tarifa base no puede ser nula.");
        Objects.requireNonNull(tipsAmount, "El monto de propinas no puede ser nulo.");
        Objects.requireNonNull(attendanceBonus, "El bono de asistencia no puede ser nulo.");
        Objects.requireNonNull(totalAmount, "La ganancia final no puede ser nula.");
        Objects.requireNonNull(baseFarePercentage, "El porcentaje de tarifa base no puede ser nulo.");
        Objects.requireNonNull(tipsPercentage, "El porcentaje de propinas no puede ser nulo.");
        Objects.requireNonNull(attendanceBonusPercentage, "El porcentaje de bono de asistencia no puede ser nulo.");

        if (orderId.isBlank()) {
            throw new IllegalArgumentException("El ID del pedido no puede estar vacío.");
        }
        if (!isCompletedDeliveryStatus(status)) {
            throw new OrderNotDeliveredException();
        }
        if (baseFare.compareTo(BigDecimal.ZERO) < 0
                || tipsAmount.compareTo(BigDecimal.ZERO) < 0
                || attendanceBonus.compareTo(BigDecimal.ZERO) < 0
                || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los montos del desglose no pueden ser negativos.");
        }

        baseFare = baseFare.setScale(2, RoundingMode.HALF_UP);
        tipsAmount = tipsAmount.setScale(2, RoundingMode.HALF_UP);
        attendanceBonus = attendanceBonus.setScale(2, RoundingMode.HALF_UP);
        totalAmount = totalAmount.setScale(2, RoundingMode.HALF_UP);
        baseFarePercentage = baseFarePercentage.setScale(2, RoundingMode.HALF_UP);
        tipsPercentage = tipsPercentage.setScale(2, RoundingMode.HALF_UP);
        attendanceBonusPercentage = attendanceBonusPercentage.setScale(2, RoundingMode.HALF_UP);
    }

    public static CommissionBreakdown of(
            String orderId,
            String status,
            BigDecimal baseFare,
            BigDecimal tipsAmount,
            BigDecimal attendanceBonus
    ) {
        Objects.requireNonNull(orderId, "El ID del pedido no puede ser nulo.");
        Objects.requireNonNull(status, "El estado del pedido no puede ser nulo.");
        Objects.requireNonNull(baseFare, "La tarifa base no puede ser nula.");
        Objects.requireNonNull(tipsAmount, "El monto de propinas no puede ser nulo.");
        Objects.requireNonNull(attendanceBonus, "El bono de asistencia no puede ser nulo.");

        if (!isCompletedDeliveryStatus(status)) {
            throw new OrderNotDeliveredException();
        }
        if (baseFare.compareTo(BigDecimal.ZERO) < 0
                || tipsAmount.compareTo(BigDecimal.ZERO) < 0
                || attendanceBonus.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los montos del desglose no pueden ser negativos.");
        }

        BigDecimal scaledBase = baseFare.setScale(2, RoundingMode.HALF_UP);
        BigDecimal scaledTips = tipsAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal scaledBonus = attendanceBonus.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = scaledBase.add(scaledTips).add(scaledBonus).setScale(2, RoundingMode.HALF_UP);

        BigDecimal basePct;
        BigDecimal tipsPct;
        BigDecimal bonusPct;

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            basePct = ZERO_SCALED;
            tipsPct = ZERO_SCALED;
            bonusPct = ZERO_SCALED;
        } else if (scaledBonus.compareTo(BigDecimal.ZERO) == 0 && scaledTips.compareTo(BigDecimal.ZERO) == 0) {
            basePct = HUNDRED;
            tipsPct = ZERO_SCALED;
            bonusPct = ZERO_SCALED;
        } else if (scaledBonus.compareTo(BigDecimal.ZERO) == 0) {
            basePct = scaledBase.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
            tipsPct = HUNDRED.subtract(basePct).max(ZERO_SCALED).setScale(2, RoundingMode.HALF_UP);
            bonusPct = ZERO_SCALED;
        } else {
            basePct = scaledBase.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
            tipsPct = scaledTips.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
            bonusPct = HUNDRED.subtract(basePct).subtract(tipsPct).max(ZERO_SCALED).setScale(2, RoundingMode.HALF_UP);
        }

        return new CommissionBreakdown(
                orderId.trim(),
                status,
                scaledBase,
                scaledTips,
                scaledBonus,
                total,
                basePct,
                tipsPct,
                bonusPct
        );
    }

    public static CommissionBreakdown ofDelivered(
            String orderId,
            BigDecimal baseFare,
            BigDecimal tipsAmount,
            BigDecimal attendanceBonus
    ) {
        return of(orderId, DeliveryOrder.DELIVERED_STATUS, baseFare, tipsAmount, attendanceBonus);
    }

    public BigDecimal totalPercentage() {
        return baseFarePercentage.add(tipsPercentage).add(attendanceBonusPercentage).setScale(2, RoundingMode.HALF_UP);
    }

    public String formattedBaseFarePercentage() {
        return formatPercentage(baseFarePercentage);
    }

    public String formattedTipsPercentage() {
        return formatPercentage(tipsPercentage);
    }

    public String formattedAttendanceBonusPercentage() {
        return formatPercentage(attendanceBonusPercentage);
    }

    public static String formatPercentage(BigDecimal percentage) {
        BigDecimal safePercentage = (percentage != null) ? percentage.stripTrailingZeros() : BigDecimal.ZERO;
        if (safePercentage.scale() <= 0) {
            return safePercentage.toPlainString() + "%";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("es", "AR"));
        symbols.setDecimalSeparator(',');
        DecimalFormat decimalFormat = new DecimalFormat("0.##", symbols);
        return decimalFormat.format(safePercentage) + "%";
    }

    public static boolean isCompletedDeliveryStatus(String status) {
        if (status == null) {
            return false;
        }
        String trimmed = status.trim();
        return DeliveryOrder.DELIVERED_STATUS.equalsIgnoreCase(trimmed)
                || DeliveryOrder.DELIVERED_CODE.equalsIgnoreCase(trimmed);
    }
}
