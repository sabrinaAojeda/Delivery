package org.jala.edu.delivery.infrastructure.adapter.out.pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PdfBoxGeneratorAdapterTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Debe generar un archivo PDF solo con pedidos pagados, encabezado, rango de fechas y 2 decimales")
    void shouldGenerateRealPdfFileOnDiskWithPaidOrdersOnly() throws IOException {
        PdfBoxGeneratorAdapter adapter = new PdfBoxGeneratorAdapter();
        Path outputPath = tempDir.resolve("Resumen_Ganancias_REP-001_20261001_20261031.pdf");

        List<CommissionHistoryItem> commissions = List.of(
                new CommissionHistoryItem(
                        "ORD-001",
                        LocalDateTime.of(2026, 10, 20, 11, 30),
                        new BigDecimal("2500.00"),
                        PaymentStatus.PENDING
                ),
                new CommissionHistoryItem(
                        "ORD-102",
                        LocalDateTime.of(2026, 10, 14, 19, 45),
                        new BigDecimal("2000.00"),
                        PaymentStatus.PAID
                ),
                new CommissionHistoryItem(
                        "ORD-101",
                        LocalDateTime.of(2026, 10, 10, 14, 15),
                        new BigDecimal("1500.00"),
                        PaymentStatus.PAID
                )
        );
        BigDecimal totalAmount = new BigDecimal("3500.00");

        Path resultPath = adapter.generateCommissionSummaryPdf(
                "REP-001",
                "Juan Perez",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31),
                commissions,
                totalAmount,
                outputPath
        );

        assertNotNull(resultPath);
        assertTrue(Files.exists(resultPath));
        assertTrue(Files.size(resultPath) > 0);

        try (PDDocument document = Loader.loadPDF(resultPath.toFile())) {
            assertEquals(1, document.getNumberOfPages());
            String extractedText = new PDFTextStripper().getText(document);
            assertTrue(extractedText.contains("RESUMEN FINANCIERO DE COMISIONES"));
            assertTrue(extractedText.contains("Juan Perez (REP-001)"));
            assertTrue(extractedText.contains("01/10/2026 - 31/10/2026"));
            assertTrue(extractedText.contains("Total de entregas pagadas: 2"));
            assertTrue(extractedText.contains("ORD-102"));
            assertTrue(extractedText.contains("ORD-101"));
            assertFalse(extractedText.contains("ORD-001"));
            assertTrue(extractedText.contains("$ 3.500,00"));
        }
    }
}
