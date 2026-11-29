package org.jala.edu.delivery.application.usecase;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.delivery.application.port.OrderRepositoryPort;
import org.jala.edu.delivery.application.port.in.FilterCourierEarningsByDateRangeQuery;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.DateRange;
import org.jala.edu.delivery.domain.DeliveryOrder;
import org.jala.edu.delivery.domain.EarningsSummary;
import org.jala.edu.delivery.domain.FilteredEarningsResult;
import org.springframework.stereotype.Service;

@Service
public class FilterCourierEarningsByDateRangeUseCase
        implements UseCase<FilterCourierEarningsByDateRangeQuery, FilteredEarningsResult> {

    private static final Comparator<CommissionHistoryItem> BY_DELIVERED_AT_DESC =
            Comparator.comparing(CommissionHistoryItem::deliveredAt).reversed();

    private final OrderRepositoryPort orderRepositoryPort;
    private final CommissionHistoryRepositoryPort commissionHistoryRepositoryPort;

    public FilterCourierEarningsByDateRangeUseCase(
            OrderRepositoryPort orderRepositoryPort,
            CommissionHistoryRepositoryPort commissionHistoryRepositoryPort
    ) {
        this.orderRepositoryPort = Objects.requireNonNull(
                orderRepositoryPort,
                "El puerto OrderRepositoryPort es obligatorio."
        );
        this.commissionHistoryRepositoryPort = Objects.requireNonNull(
                commissionHistoryRepositoryPort,
                "El puerto CommissionHistoryRepositoryPort es obligatorio."
        );
    }

    @Override
    public FilteredEarningsResult execute(FilterCourierEarningsByDateRangeQuery query) {
        Objects.requireNonNull(query, "La consulta de filtrado no puede ser nula.");

        DateRange dateRange = query.toDateRange();
        String courierId = query.courierId();

        List<DeliveryOrder> orders = orderRepositoryPort.findByRepartidorId(courierId);
        List<DeliveryOrder> deliveredInPeriod = (orders == null ? List.<DeliveryOrder>of() : orders).stream()
                .filter(Objects::nonNull)
                .filter(order -> order.isDeliveredWithin(dateRange))
                .toList();

        if (deliveredInPeriod.isEmpty()) {
            return FilteredEarningsResult.empty();
        }

        BigDecimal totalEarnings = deliveredInPeriod.stream()
                .filter(DeliveryOrder::isPaid)
                .map(DeliveryOrder::commissionAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        EarningsSummary summary = new EarningsSummary(totalEarnings, deliveredInPeriod.size());

        Set<String> deliveredOrderIds = deliveredInPeriod.stream()
                .map(DeliveryOrder::orderId)
                .collect(Collectors.toSet());

        List<CommissionHistoryItem> historyInPeriod = commissionHistoryRepositoryPort
                .findByCourierIdAndDateRangeOrderByDeliveredAtDesc(
                        courierId,
                        dateRange.startDateTime(),
                        dateRange.endDateTime()
                );

        List<CommissionHistoryItem> filteredDeliveries = (historyInPeriod == null ? List.<CommissionHistoryItem>of() : historyInPeriod)
                .stream()
                .filter(Objects::nonNull)
                .filter(item -> dateRange.contains(item.deliveredAt()))
                .filter(item -> deliveredOrderIds.contains(item.orderId()))
                .sorted(BY_DELIVERED_AT_DESC)
                .toList();

        return new FilteredEarningsResult(summary, filteredDeliveries);
    }
}
