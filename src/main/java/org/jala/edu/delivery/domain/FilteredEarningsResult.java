package org.jala.edu.delivery.domain;

import java.util.List;
import java.util.Objects;

public record FilteredEarningsResult(
        EarningsSummary summary,
        List<CommissionHistoryItem> deliveries
) {

    public FilteredEarningsResult {
        Objects.requireNonNull(summary, "El resumen de ganancias no puede ser nulo.");
        Objects.requireNonNull(deliveries, "La lista de entregas no puede ser nula.");
        deliveries = List.copyOf(deliveries);
    }

    public static FilteredEarningsResult empty() {
        return new FilteredEarningsResult(EarningsSummary.empty(), List.of());
    }
}
