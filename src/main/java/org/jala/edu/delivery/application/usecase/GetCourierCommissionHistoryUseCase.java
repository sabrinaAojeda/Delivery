package org.jala.edu.delivery.application.usecase;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.delivery.application.port.in.GetCourierCommissionHistoryQuery;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.springframework.stereotype.Service;

@Service
public class GetCourierCommissionHistoryUseCase
        implements UseCase<GetCourierCommissionHistoryQuery, List<CommissionHistoryItem>> {

    private static final Comparator<CommissionHistoryItem> BY_DELIVERED_AT_DESC =
            Comparator.comparing(CommissionHistoryItem::deliveredAt).reversed();

    private final CommissionHistoryRepositoryPort commissionHistoryRepositoryPort;

    public GetCourierCommissionHistoryUseCase(
            CommissionHistoryRepositoryPort commissionHistoryRepositoryPort
    ) {
        this.commissionHistoryRepositoryPort = Objects.requireNonNull(
                commissionHistoryRepositoryPort,
                "El puerto CommissionHistoryRepositoryPort es obligatorio."
        );
    }

    @Override
    public List<CommissionHistoryItem> execute(GetCourierCommissionHistoryQuery query) {
        Objects.requireNonNull(query, "La consulta GetCourierCommissionHistoryQuery no puede ser nula.");

        List<CommissionHistoryItem> records =
                commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc(query.courierId());

        if (records == null || records.isEmpty()) {
            return List.of();
        }

        return records.stream()
                .filter(Objects::nonNull)
                .sorted(BY_DELIVERED_AT_DESC)
                .toList();
    }
}
