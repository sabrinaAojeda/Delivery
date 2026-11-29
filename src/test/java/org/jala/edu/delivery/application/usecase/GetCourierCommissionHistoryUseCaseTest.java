package org.jala.edu.delivery.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.jala.edu.delivery.application.port.in.GetCourierCommissionHistoryQuery;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.infrastructure.adapter.out.persistence.InMemoryCommissionHistoryAdapter;
import org.junit.jupiter.api.Test;

class GetCourierCommissionHistoryUseCaseTest {

    private final GetCourierCommissionHistoryUseCase useCase =
            new GetCourierCommissionHistoryUseCase(new InMemoryCommissionHistoryAdapter());

    @Test
    void returnsCommissionHistorySortedDescendingByDeliveredAtForAuthenticatedCourier() {
        List<CommissionHistoryItem> history = useCase.execute(
                new GetCourierCommissionHistoryQuery("REP-001")
        );

        assertThat(history).hasSize(3);

        assertThat(history.get(0).orderId()).isEqualTo("ORD-103");
        assertThat(history.get(0).deliveredAt()).isEqualTo(LocalDateTime.of(2026, 10, 28, 12, 30));
        assertThat(history.get(0).commissionAmount()).isEqualByComparingTo(new BigDecimal("1800.00"));
        assertThat(history.get(0).paymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(history.get(0).paymentStatusCode()).isEqualTo("PENDING");
        assertThat(history.get(0).paymentStatusLabel()).isEqualTo("Pendiente");

        assertThat(history.get(1).orderId()).isEqualTo("ORD-102");
        assertThat(history.get(1).paymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(history.get(1).paymentStatusLabel()).isEqualTo("Pagado");

        assertThat(history.get(2).orderId()).isEqualTo("ORD-101");
        assertThat(history.get(2).paymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void returnsEmptyCollectionWithoutThrowingExceptionWhenCourierHasNoCommissions() {
        List<CommissionHistoryItem> history = useCase.execute(
                new GetCourierCommissionHistoryQuery("REP-002")
        );

        assertThat(history).isNotNull().isEmpty();
    }

    @Test
    void enforcesPrivacyByNotReturningOtherCouriersCommissions() {
        List<CommissionHistoryItem> history = useCase.execute(
                new GetCourierCommissionHistoryQuery("REP-999")
        );

        assertThat(history).isEmpty();
    }

    @Test
    void rejectsNullOrBlankCourierIdInQuery() {
        assertThatThrownBy(() -> new GetCourierCommissionHistoryQuery(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
