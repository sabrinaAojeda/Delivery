package org.jala.edu.delivery.application.usecase;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.jala.edu.core.application.usecase.UseCase;
import org.jala.edu.delivery.application.port.in.GenerateCommissionPdfCommand;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.application.port.out.PdfGeneratorPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.CommissionReportData;
import org.jala.edu.delivery.domain.EmptyCommissionHistoryException;
import org.jala.edu.delivery.domain.InvalidDateRangeException;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.domain.PdfGenerationException;
import org.springframework.stereotype.Service;

@Service
public class GenerateCommissionPdfUseCase implements UseCase<GenerateCommissionPdfCommand, Path> {

    private final CommissionHistoryRepositoryPort commissionHistoryRepositoryPort;
    private final PdfGeneratorPort pdfGeneratorPort;

    public GenerateCommissionPdfUseCase(
            CommissionHistoryRepositoryPort commissionHistoryRepositoryPort,
            PdfGeneratorPort pdfGeneratorPort
    ) {
        this.commissionHistoryRepositoryPort = Objects.requireNonNull(
                commissionHistoryRepositoryPort,
                "El puerto CommissionHistoryRepositoryPort es obligatorio."
        );
        this.pdfGeneratorPort = Objects.requireNonNull(
                pdfGeneratorPort,
                "El puerto PdfGeneratorPort es obligatorio."
        );
    }

    @Override
    public Path execute(GenerateCommissionPdfCommand command) {
        Objects.requireNonNull(command, "El comando GenerateCommissionPdfCommand no puede ser nulo.");

        validateDateRange(command.startDate(), command.endDate());

        List<CommissionHistoryItem> history = commissionHistoryRepositoryPort
                .findByCourierIdOrderByDeliveredAtDesc(command.courierId());

        List<CommissionHistoryItem> paidHistoryInPeriod = filterPaidByDateRange(
                history,
                command.startDate(),
                command.endDate()
        );

        if (paidHistoryInPeriod.isEmpty()) {
            throw new EmptyCommissionHistoryException(
                    EmptyCommissionHistoryException.EMPTY_PERIOD_EARNINGS_MESSAGE
            );
        }

        CommissionReportData reportData = CommissionReportData.of(
                command.courierId(),
                command.courierName(),
                command.startDate(),
                command.endDate(),
                paidHistoryInPeriod
        );

        try {
            return pdfGeneratorPort.generateCommissionSummaryPdf(
                    reportData.courierId(),
                    reportData.courierName(),
                    reportData.startDate(),
                    reportData.endDate(),
                    reportData.commissions(),
                    reportData.totalAmount(),
                    command.outputPath()
            );
        } catch (RuntimeException exception) {
            throw new PdfGenerationException(
                    PdfGenerationException.DEFAULT_PDF_ERROR_MESSAGE,
                    exception
            );
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new InvalidDateRangeException(
                    InvalidDateRangeException.START_DATE_AFTER_END_DATE_MESSAGE
            );
        }
    }

    private List<CommissionHistoryItem> filterPaidByDateRange(
            List<CommissionHistoryItem> history,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        return history.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.paymentStatus() == PaymentStatus.PAID)
                .filter(item -> isWithinDateRange(item, startDate, endDate))
                .toList();
    }

    private boolean isWithinDateRange(
            CommissionHistoryItem item,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null && endDate == null) {
            return true;
        }
        if (item.deliveredAt() == null) {
            return false;
        }
        LocalDate deliveredDate = item.deliveredAt().toLocalDate();
        if (startDate != null && deliveredDate.isBefore(startDate)) {
            return false;
        }
        if (endDate != null && deliveredDate.isAfter(endDate)) {
            return false;
        }
        return true;
    }
}
