package org.jala.edu.delivery.infrastructure.adapter.out.pdf;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.jala.edu.delivery.application.port.out.PdfGeneratorPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.domain.PdfGenerationException;
import org.springframework.stereotype.Component;

@Component
public class PdfBoxGeneratorAdapter implements PdfGeneratorPort {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float MARGIN_X = 50f;
    private static final float START_Y = 770f;
    private static final float LINE_HEIGHT = 18f;

    @Override
    public Path generateCommissionSummaryPdf(
            String courierId,
            String courierName,
            LocalDate startDate,
            LocalDate endDate,
            List<CommissionHistoryItem> commissions,
            BigDecimal totalAmount,
            Path outputPath
    ) {
        Objects.requireNonNull(courierId, "El ID del repartidor no puede ser nulo.");
        Objects.requireNonNull(commissions, "La lista de comisiones no puede ser nula.");
        Objects.requireNonNull(totalAmount, "El monto total no puede ser nulo.");
        Objects.requireNonNull(outputPath, "La ruta de salida no puede ser nula.");

        List<CommissionHistoryItem> paidCommissions = commissions.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.paymentStatus() == PaymentStatus.PAID)
                .toList();

        Path normalizedPath = outputPath.toAbsolutePath().normalize();

        try {
            Path parentDir = normalizedPath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);

                PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    float currentY = START_Y;

                    currentY = writeLine(content, titleFont, 16, MARGIN_X, currentY,
                            "RESUMEN FINANCIERO DE COMISIONES");
                    currentY -= 6f;

                    currentY = writeLine(content, bodyFont, 11, MARGIN_X, currentY,
                            "Repartidor: " + formatCourierHeader(courierId, courierName));
                    currentY = writeLine(content, bodyFont, 11, MARGIN_X, currentY,
                            "Rango de fechas consultado: " + formatDateRange(startDate, endDate));
                    currentY = writeLine(content, bodyFont, 11, MARGIN_X, currentY,
                            "Fecha y hora de emision: " + LocalDateTime.now().format(DATE_TIME_FORMATTER));
                    currentY = writeLine(content, bodyFont, 11, MARGIN_X, currentY,
                            "Total de entregas pagadas: " + paidCommissions.size());
                    currentY = writeLine(content, titleFont, 12, MARGIN_X, currentY,
                            "Saldo total acumulado (Pagado): " + formatCurrency(totalAmount));

                    currentY -= 10f;
                    currentY = writeLine(content, titleFont, 11, MARGIN_X, currentY,
                            "--------------------------------------------------------------------------------");
                    currentY = writeLine(content, titleFont, 11, MARGIN_X, currentY,
                            "ID Pedido       | Fecha y Hora Entrega | Estado de Pago | Monto Comision");
                    currentY = writeLine(content, titleFont, 11, MARGIN_X, currentY,
                            "--------------------------------------------------------------------------------");

                    for (CommissionHistoryItem item : paidCommissions) {
                        if (currentY < 90f) {
                            break;
                        }
                        String row = String.format(
                                "%-15s | %-20s | %-14s | %s",
                                sanitizePdfText(item.orderId()),
                                item.deliveredAt().format(DATE_TIME_FORMATTER),
                                sanitizePdfText(item.paymentStatusLabel()),
                                formatCurrency(item.commissionAmount())
                        );
                        currentY = writeLine(content, bodyFont, 10, MARGIN_X, currentY, row);
                    }

                    currentY = writeLine(content, titleFont, 11, MARGIN_X, currentY,
                            "--------------------------------------------------------------------------------");
                    currentY = writeLine(content, titleFont, 11, MARGIN_X, currentY,
                            "TOTAL PAGADO: " + formatCurrency(totalAmount));
                }

                document.save(normalizedPath.toFile());
            }

            return normalizedPath;
        } catch (IOException exception) {
            throw new PdfGenerationException(
                    PdfGenerationException.DEFAULT_PDF_ERROR_MESSAGE,
                    exception
            );
        }
    }

    private String formatCourierHeader(String courierId, String courierName) {
        if (courierName == null || courierName.isBlank() || courierName.trim().equals(courierId.trim())) {
            return courierId.trim();
        }
        return courierName.trim() + " (" + courierId.trim() + ")";
    }

    private String formatDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null) {
            return startDate.format(DATE_FORMATTER) + " - " + endDate.format(DATE_FORMATTER);
        }
        if (startDate != null) {
            return "Desde " + startDate.format(DATE_FORMATTER);
        }
        if (endDate != null) {
            return "Hasta " + endDate.format(DATE_FORMATTER);
        }
        return "Historial completo";
    }

    private float writeLine(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            float x,
            float y,
            String text
    ) throws IOException {
        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(x, y);
        content.showText(sanitizePdfText(text));
        content.endText();
        return y - LINE_HEIGHT;
    }

    private String sanitizePdfText(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")
                .replace("Á", "A").replace("É", "E").replace("Í", "I").replace("Ó", "O").replace("Ú", "U")
                .replace("ñ", "n").replace("Ñ", "N");
    }

    public static String formatCurrency(BigDecimal amount) {
        BigDecimal safeAmount = (amount != null ? amount : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("es", "AR"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat decimalFormat = new DecimalFormat("#,##0.00", symbols);
        return "$ " + decimalFormat.format(safeAmount);
    }
}
