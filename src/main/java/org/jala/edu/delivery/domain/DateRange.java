package org.jala.edu.delivery.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

public record DateRange(
        LocalDate startDate,
        LocalDate endDate
) {

    private static final LocalTime START_OF_DAY = LocalTime.of(0, 0, 0);
    private static final LocalTime END_OF_DAY = LocalTime.of(23, 59, 59, 999_999_999);

    public DateRange {
        Objects.requireNonNull(startDate, "La fecha de inicio es obligatoria.");
        Objects.requireNonNull(endDate, "La fecha de fin es obligatoria.");

        LocalDate today = LocalDate.now();
        if (startDate.isAfter(today) || endDate.isAfter(today)) {
            throw new InvalidDateRangeException(InvalidDateRangeException.FUTURE_DATE_NOT_ALLOWED_MESSAGE);
        }

        if (endDate.isBefore(startDate)) {
            throw new InvalidDateRangeException(InvalidDateRangeException.END_DATE_BEFORE_START_DATE_MESSAGE);
        }
    }

    public LocalDateTime startDateTime() {
        return LocalDateTime.of(startDate, START_OF_DAY);
    }

    public LocalDateTime endDateTime() {
        return LocalDateTime.of(endDate, END_OF_DAY);
    }

    public boolean contains(LocalDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }
        return !dateTime.isBefore(startDateTime()) && !dateTime.isAfter(endDateTime());
    }
}
