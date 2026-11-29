package org.jala.edu.delivery.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.jala.edu.delivery.domain.EarningsSummary;
import org.jala.edu.delivery.infrastructure.adapter.in.ui.EarningsController;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryOrderAdapter;
import org.junit.jupiter.api.Test;

class GetRepartidorEarningsUseCaseTest {

    private final GetRepartidorEarningsUseCase useCase =
            new GetRepartidorEarningsUseCase(new InMemoryOrderAdapter());

    @Test
    void sumsOnlyPaidDeliveredOrdersForRep001ExcludingPendingCommissions() {
        EarningsSummary summary = useCase.execute("REP-001");

        assertThat(summary.totalEarnings()).isEqualByComparingTo(new BigDecimal("3500.00"));
        assertThat(summary.completedDeliveriesCount()).isEqualTo(3);
        assertThat(EarningsController.formatCurrency(summary.totalEarnings())).isEqualTo("$ 3.500,00");
    }

    @Test
    void returnsZeroBalanceAndZeroCountWhenNoDeliveredOrdersForRep002() {
        EarningsSummary summary = useCase.execute("REP-002");

        assertThat(summary.totalEarnings()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.completedDeliveriesCount()).isZero();
        assertThat(EarningsController.formatCurrency(summary.totalEarnings())).isEqualTo("$ 0,00");
    }

    @Test
    void rejectsNullOrBlankRepartidorId() {
        assertThatThrownBy(() -> useCase.execute(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
