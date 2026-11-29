package org.jala.edu.delivery.application.port.out;

import java.time.LocalDateTime;
import java.util.List;
import org.jala.edu.delivery.domain.CommissionHistoryItem;

public interface CommissionHistoryRepositoryPort {

    List<CommissionHistoryItem> findByCourierIdOrderByDeliveredAtDesc(String courierId);

    default List<CommissionHistoryItem> findByCourierIdAndDateRangeOrderByDeliveredAtDesc(
            String courierId,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime
    ) {
        return findByCourierIdOrderByDeliveredAtDesc(courierId).stream()
                .filter(item -> item.deliveredAt() != null
                        && !item.deliveredAt().isBefore(startDateTime)
                        && !item.deliveredAt().isAfter(endDateTime))
                .toList();
    }
}
