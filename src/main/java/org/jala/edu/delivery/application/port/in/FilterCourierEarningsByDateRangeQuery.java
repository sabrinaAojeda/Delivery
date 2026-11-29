package org.jala.edu.delivery.application.port.in;

import java.time.LocalDate;
import org.jala.edu.delivery.domain.DateRange;

public record FilterCourierEarningsByDateRangeQuery(
        String courierId,
        LocalDate startDate,
        LocalDate endDate
) {

    public FilterCourierEarningsByDateRangeQuery {
        if (courierId == null || courierId.isBlank()) {
            throw new IllegalArgumentException("El courier_id del repartidor es obligatorio.");
        }
        courierId = courierId.trim();
        new DateRange(startDate, endDate);
    }

    public DateRange toDateRange() {
        return new DateRange(startDate, endDate);
    }
}
