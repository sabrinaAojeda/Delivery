package org.jala.edu.delivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public record CommissionReportData(
        String courierId,
        String courierName,
        LocalDate startDate,
        LocalDate endDate,
        LocalDateTime generatedAt,
        List<CommissionHistoryItem> commissions,
        int completedDeliveriesCount,
        BigDecimal totalAmount
) {

    public CommissionReportData {
        if (courierId == null || courierId.isBlank()) {
            throw new IllegalArgumentException("El identificador del repartidor es obligatorio.");
        }
        Objects.requireNonNull(generatedAt, "La fecha de emisión del reporte no puede ser nula.");
        if (commissions == null || commissions.isEmpty()) {
            throw new EmptyCommissionHistoryException();
        }
        if (completedDeliveriesCount < 0) {
            throw new IllegalArgumentException("La cantidad de entregas completadas no puede ser negativa.");
        }
        Objects.requireNonNull(totalAmount, "El saldo total acumulado no puede ser nulo.");
        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo total acumulado no puede ser negativo.");
        }

        courierId = courierId.trim();
        courierName = (courierName == null || courierName.isBlank()) ? courierId : courierName.trim();
        commissions = List.copyOf(commissions);
        totalAmount = totalAmount.setScale(2, RoundingMode.HALF_UP);
    }

    public CommissionReportData(
            String courierId,
            LocalDateTime generatedAt,
            List<CommissionHistoryItem> commissions,
            int completedDeliveriesCount,
            BigDecimal totalAmount
    ) {
        this(
                courierId,
                courierId,
                null,
                null,
                generatedAt,
                commissions,
                completedDeliveriesCount,
                totalAmount
        );
    }

    public static CommissionReportData of(String courierId, List<CommissionHistoryItem> rawCommissions) {
        return of(courierId, courierId, null, null, rawCommissions);
    }

    public static CommissionReportData of(
            String courierId,
            String courierName,
            LocalDate startDate,
            LocalDate endDate,
            List<CommissionHistoryItem> rawCommissions
    ) {
        if (rawCommissions == null || rawCommissions.isEmpty()) {
            throw new EmptyCommissionHistoryException();
        }

        List<CommissionHistoryItem> paidCommissions = rawCommissions.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.paymentStatus() == PaymentStatus.PAID)
                .toList();

        if (paidCommissions.isEmpty()) {
            throw new EmptyCommissionHistoryException();
        }

        BigDecimal totalAmount = paidCommissions.stream()
                .map(CommissionHistoryItem::commissionAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new CommissionReportData(
                courierId,
                courierName,
                startDate,
                endDate,
                LocalDateTime.now(),
                paidCommissions,
                paidCommissions.size(),
                totalAmount
        );
    }
}
