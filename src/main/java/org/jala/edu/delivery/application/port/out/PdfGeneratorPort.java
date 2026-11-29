package org.jala.edu.delivery.application.port.out;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.CommissionReportData;

public interface PdfGeneratorPort {

    Path generateCommissionSummaryPdf(
            String courierId,
            String courierName,
            LocalDate startDate,
            LocalDate endDate,
            List<CommissionHistoryItem> commissions,
            BigDecimal totalAmount,
            Path outputPath
    );

    default Path generateCommissionSummaryPdf(
            String courierId,
            List<CommissionHistoryItem> commissions,
            BigDecimal totalAmount,
            Path outputPath
    ) {
        return generateCommissionSummaryPdf(
                courierId,
                courierId,
                null,
                null,
                commissions,
                totalAmount,
                outputPath
        );
    }

    default Path generate(CommissionReportData reportData, Path outputPath) {
        return generateCommissionSummaryPdf(
                reportData.courierId(),
                reportData.courierName(),
                reportData.startDate(),
                reportData.endDate(),
                reportData.commissions(),
                reportData.totalAmount(),
                outputPath
        );
    }
}
