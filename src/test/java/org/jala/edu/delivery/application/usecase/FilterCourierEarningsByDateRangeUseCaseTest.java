package org.jala.edu.delivery.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.jala.edu.delivery.application.port.in.FilterCourierEarningsByDateRangeQuery;
import org.jala.edu.delivery.domain.FilteredEarningsResult;
import org.jala.edu.delivery.domain.InvalidDateRangeException;
import org.jala.edu.delivery.infrastructure.adapter.in.ui.EarningsController;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryCommissionHistoryAdapter;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryOrderAdapter;
import org.junit.jupiter.api.Test;

class FilterCourierEarningsByDateRangeUseCaseTest {

    private final FilterCourierEarningsByDateRangeUseCase useCase =
            new FilterCourierEarningsByDateRangeUseCase(
                    new InMemoryOrderAdapter(),
                    new InMemoryCommissionHistoryAdapter()
            );

    @Test
    void filtersOnlyDeliveredOrdersWithinFirstFortnightOfOctober() {
        FilterCourierEarningsByDateRangeQuery query = new FilterCourierEarningsByDateRangeQuery(
                "REP-001",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 15)
        );

        FilteredEarningsResult result = useCase.execute(query);

        assertThat(result.summary().totalEarnings()).isEqualByComparingTo(new BigDecimal("3500.00"));
        assertThat(result.summary().completedDeliveriesCount()).isEqualTo(2);
        assertThat(EarningsController.formatCurrency(result.summary().totalEarnings())).isEqualTo("$ 3.500,00");
        assertThat(result.deliveries()).hasSize(2);
        assertThat(result.deliveries().get(0).orderId()).isEqualTo("ORD-102");
        assertThat(result.deliveries().get(1).orderId()).isEqualTo("ORD-101");
    }

    @Test
    void excludesPendingCommissionsFromTotalEarningsWhenFilteringFullMonth() {
        FilterCourierEarningsByDateRangeQuery query = new FilterCourierEarningsByDateRangeQuery(
                "REP-001",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31)
        );

        FilteredEarningsResult result = useCase.execute(query);

        assertThat(result.summary().totalEarnings()).isEqualByComparingTo(new BigDecimal("3500.00"));
        assertThat(result.summary().completedDeliveriesCount()).isEqualTo(3);
        assertThat(result.deliveries()).hasSize(3);
    }

    @Test
    void throwsInvalidDateRangeExceptionWhenEndDateIsBeforeStartDate() {
        assertThatThrownBy(() -> new FilterCourierEarningsByDateRangeQuery(
                "REP-001",
                LocalDate.of(2026, 10, 15),
                LocalDate.of(2026, 10, 1)
        ))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessage("La fecha de fin no puede ser menor a la fecha de inicio");
    }

    @Test
    void throwsInvalidDateRangeExceptionWhenDateIsInTheFuture() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertThatThrownBy(() -> new FilterCourierEarningsByDateRangeQuery(
                "REP-001",
                LocalDate.of(2026, 10, 1),
                tomorrow
        ))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessage(InvalidDateRangeException.FUTURE_DATE_NOT_ALLOWED_MESSAGE);
    }

    @Test
    void returnsZeroBalanceZeroCountAndEmptyListWhenPeriodHasNoDeliveredOrders() {
        FilterCourierEarningsByDateRangeQuery query = new FilterCourierEarningsByDateRangeQuery(
                "REP-001",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 15)
        );

        FilteredEarningsResult result = useCase.execute(query);

        assertThat(result.summary().totalEarnings()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.summary().completedDeliveriesCount()).isZero();
        assertThat(EarningsController.formatCurrency(result.summary().totalEarnings())).isEqualTo("$ 0,00");
        assertThat(result.deliveries()).isEmpty();
    }
}
