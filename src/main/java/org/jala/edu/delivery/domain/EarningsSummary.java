package org.jala.edu.delivery.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record EarningsSummary(
        BigDecimal totalEarnings,
        int completedDeliveriesCount
) {

    public EarningsSummary {
        Objects.requireNonNull(totalEarnings, "El saldo total acumulado no puede ser nulo.");
        if (totalEarnings.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo total acumulado no puede ser negativo.");
        }
        if (completedDeliveriesCount < 0) {
            throw new IllegalArgumentException("El contador de entregas finalizadas no puede ser negativo.");
        }
    }

    public static EarningsSummary empty() {
        return new EarningsSummary(BigDecimal.ZERO, 0);
    }

    public boolean hasCompletedDeliveries() {
        return completedDeliveriesCount > 0;
    }
}
