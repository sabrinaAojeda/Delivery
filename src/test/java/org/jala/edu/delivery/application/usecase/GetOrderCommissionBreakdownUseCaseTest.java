package org.jala.edu.delivery.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.jala.edu.delivery.application.port.in.GetOrderCommissionBreakdownQuery;
import org.jala.edu.delivery.domain.CommissionBreakdown;
import org.jala.edu.delivery.domain.OrderNotDeliveredException;
import org.jala.edu.delivery.infrastructure.adapter.in.ui.EarningsController;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryCommissionHistoryAdapter;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryOrderAdapter;
import org.junit.jupiter.api.Test;

class GetOrderCommissionBreakdownUseCaseTest {

    private final GetOrderCommissionBreakdownUseCase useCase =
            new GetOrderCommissionBreakdownUseCase(
                    new InMemoryOrderAdapter(),
                    new InMemoryCommissionHistoryAdapter()
            );

    @Test
    void scenario1_returnsExactAmountsAndPercentagesForThreeComponentDelivery() {
        CommissionBreakdown breakdown = useCase.execute(
                new GetOrderCommissionBreakdownQuery("REP-001", "ORD-102")
        );

        assertThat(breakdown.orderId()).isEqualTo("ORD-102");
        assertThat(breakdown.totalAmount()).isEqualByComparingTo(new BigDecimal("2000.00"));
        assertThat(breakdown.baseFare()).isEqualByComparingTo(new BigDecimal("1200.00"));
        assertThat(breakdown.tipsAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(breakdown.attendanceBonus()).isEqualByComparingTo(new BigDecimal("300.00"));

        assertThat(breakdown.baseFarePercentage()).isEqualByComparingTo(new BigDecimal("60.00"));
        assertThat(breakdown.tipsPercentage()).isEqualByComparingTo(new BigDecimal("25.00"));
        assertThat(breakdown.attendanceBonusPercentage()).isEqualByComparingTo(new BigDecimal("15.00"));
        assertThat(breakdown.totalPercentage()).isEqualByComparingTo(new BigDecimal("100.00"));

        assertThat(EarningsController.formatCurrency(breakdown.totalAmount())).isEqualTo("$ 2.000,00");
        assertThat(EarningsController.formatCurrency(breakdown.baseFare())).isEqualTo("$ 1.200,00");
        assertThat(EarningsController.formatCurrency(breakdown.tipsAmount())).isEqualTo("$ 500,00");
        assertThat(EarningsController.formatCurrency(breakdown.attendanceBonus())).isEqualTo("$ 300,00");
        assertThat(breakdown.formattedBaseFarePercentage()).isEqualTo("60%");
        assertThat(breakdown.formattedTipsPercentage()).isEqualTo("25%");
        assertThat(breakdown.formattedAttendanceBonusPercentage()).isEqualTo("15%");
    }

    @Test
    void scenario2_returns100PercentBaseFareAndZeroForTipsAndBonusWithoutErrors() {
        CommissionBreakdown breakdown = useCase.execute(
                new GetOrderCommissionBreakdownQuery("REP-001", "ORD-101")
        );

        assertThat(breakdown.orderId()).isEqualTo("ORD-101");
        assertThat(breakdown.totalAmount()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(breakdown.baseFare()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(breakdown.tipsAmount()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(breakdown.attendanceBonus()).isEqualByComparingTo(new BigDecimal("0.00"));

        assertThat(breakdown.baseFarePercentage()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(breakdown.tipsPercentage()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(breakdown.attendanceBonusPercentage()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(breakdown.totalPercentage()).isEqualByComparingTo(new BigDecimal("100.00"));

        assertThat(EarningsController.formatCurrency(breakdown.baseFare())).isEqualTo("$ 1.500,00");
        assertThat(EarningsController.formatCurrency(breakdown.tipsAmount())).isEqualTo("$ 0,00");
        assertThat(EarningsController.formatCurrency(breakdown.attendanceBonus())).isEqualTo("$ 0,00");
        assertThat(breakdown.formattedBaseFarePercentage()).isEqualTo("100%");
        assertThat(breakdown.formattedTipsPercentage()).isEqualTo("0%");
        assertThat(breakdown.formattedAttendanceBonusPercentage()).isEqualTo("0%");
    }

    @Test
    void scenario3_rejectsBreakdownWhenOrderIsStillInProgress() {
        assertThatThrownBy(() -> useCase.execute(
                new GetOrderCommissionBreakdownQuery("REP-001", "ORD-104")
        ))
                .isInstanceOf(OrderNotDeliveredException.class)
                .hasMessage(OrderNotDeliveredException.ORDER_NOT_DELIVERED_MESSAGE);

        assertThatThrownBy(() -> CommissionBreakdown.of(
                "ORD-999",
                "En ruta",
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        ))
                .isInstanceOf(OrderNotDeliveredException.class);
    }

    @Test
    void enforcesPrivacyWhenCourierQueriesAnotherCouriersOrder() {
        assertThatThrownBy(() -> useCase.execute(
                new GetOrderCommissionBreakdownQuery("REP-002", "ORD-102")
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativeAmountsInBreakdown() {
        assertThatThrownBy(() -> CommissionBreakdown.ofDelivered(
                "ORD-105",
                new BigDecimal("1000.00"),
                new BigDecimal("-50.00"),
                BigDecimal.ZERO
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
