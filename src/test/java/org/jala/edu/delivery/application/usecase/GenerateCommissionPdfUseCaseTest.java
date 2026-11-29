package org.jala.edu.delivery.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.jala.edu.delivery.application.port.in.GenerateCommissionPdfCommand;
import org.jala.edu.delivery.application.port.out.CommissionHistoryRepositoryPort;
import org.jala.edu.delivery.application.port.out.PdfGeneratorPort;
import org.jala.edu.delivery.domain.CommissionHistoryItem;
import org.jala.edu.delivery.domain.EmptyCommissionHistoryException;
import org.jala.edu.delivery.domain.InvalidDateRangeException;
import org.jala.edu.delivery.domain.PaymentStatus;
import org.jala.edu.delivery.domain.PdfGenerationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GenerateCommissionPdfUseCaseTest {

    private static final String COURIER_ID = "REP-001";
    private static final String COURIER_NAME = "Juan Perez";
    private static final LocalDate START_DATE = LocalDate.of(2026, 10, 1);
    private static final LocalDate END_DATE = LocalDate.of(2026, 10, 31);
    private static final Path OUTPUT_PATH =
            Path.of("target/test-output/Resumen_Ganancias_REP-001_20261001_20261031.pdf");

    @Mock
    private CommissionHistoryRepositoryPort commissionHistoryRepositoryPort;

    @Mock
    private PdfGeneratorPort pdfGeneratorPort;

    private GenerateCommissionPdfUseCase generateCommissionPdfUseCase;

    @BeforeEach
    void setUp() {
        generateCommissionPdfUseCase = new GenerateCommissionPdfUseCase(
                commissionHistoryRepositoryPort,
                pdfGeneratorPort
        );
    }

    @Test
    @DisplayName("Debe generar el PDF incluyendo y sumando unicamente los pedidos PAID e ignorando los PENDING")
    void shouldGeneratePdfIncludingAndSummingOnlyPaidOrdersAndCallingGeneratorWithCorrectData() {
        GenerateCommissionPdfCommand command = new GenerateCommissionPdfCommand(
                COURIER_ID,
                COURIER_NAME,
                START_DATE,
                END_DATE,
                OUTPUT_PATH
        );

        CommissionHistoryItem pendingItem = new CommissionHistoryItem(
                "ORD-103",
                LocalDateTime.of(2026, 10, 20, 11, 30),
                new BigDecimal("900.00"),
                PaymentStatus.PENDING,
                new BigDecimal("900.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
        CommissionHistoryItem paidItem1 = new CommissionHistoryItem(
                "ORD-102",
                LocalDateTime.of(2026, 10, 14, 19, 45),
                new BigDecimal("2000.00"),
                PaymentStatus.PAID,
                new BigDecimal("1200.00"),
                new BigDecimal("500.00"),
                new BigDecimal("300.00")
        );
        CommissionHistoryItem paidItem2 = new CommissionHistoryItem(
                "ORD-101",
                LocalDateTime.of(2026, 10, 10, 14, 15),
                new BigDecimal("1500.00"),
                PaymentStatus.PAID,
                new BigDecimal("1500.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        List<CommissionHistoryItem> repositoryCommissions = List.of(pendingItem, paidItem1, paidItem2);
        List<CommissionHistoryItem> expectedPaidCommissions = List.of(paidItem1, paidItem2);
        BigDecimal expectedTotalAmount = new BigDecimal("3500.00");

        when(commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc(COURIER_ID))
                .thenReturn(repositoryCommissions);
        when(pdfGeneratorPort.generateCommissionSummaryPdf(
                eq(COURIER_ID),
                eq(COURIER_NAME),
                eq(START_DATE),
                eq(END_DATE),
                eq(expectedPaidCommissions),
                eq(expectedTotalAmount),
                eq(OUTPUT_PATH)
        )).thenReturn(OUTPUT_PATH);

        Path generatedPdfPath = generateCommissionPdfUseCase.execute(command);

        assertNotNull(generatedPdfPath);
        assertEquals(OUTPUT_PATH, generatedPdfPath);

        verify(commissionHistoryRepositoryPort, times(1))
                .findByCourierIdOrderByDeliveredAtDesc(COURIER_ID);
        verify(pdfGeneratorPort, times(1))
                .generateCommissionSummaryPdf(
                        eq(COURIER_ID),
                        eq(COURIER_NAME),
                        eq(START_DATE),
                        eq(END_DATE),
                        eq(expectedPaidCommissions),
                        eq(expectedTotalAmount),
                        eq(OUTPUT_PATH)
                );
    }

    @Test
    @DisplayName("Debe lanzar InvalidDateRangeException cuando la fecha inicial es mayor que la fecha final")
    void shouldThrowInvalidDateRangeExceptionWhenStartDateIsAfterEndDate() {
        GenerateCommissionPdfCommand command = new GenerateCommissionPdfCommand(
                COURIER_ID,
                COURIER_NAME,
                LocalDate.of(2026, 10, 31),
                LocalDate.of(2026, 10, 1),
                OUTPUT_PATH
        );

        InvalidDateRangeException exception = assertThrows(
                InvalidDateRangeException.class,
                () -> generateCommissionPdfUseCase.execute(command)
        );

        assertEquals("La fecha inicial no puede ser mayor que la fecha final.", exception.getMessage());
        verifyNoInteractions(commissionHistoryRepositoryPort);
        verifyNoInteractions(pdfGeneratorPort);
    }

    @Test
    @DisplayName("Debe lanzar EmptyCommissionHistoryException cuando el historial está vacío")
    void shouldThrowEmptyCommissionHistoryExceptionWhenNoCommissionsExist() {
        GenerateCommissionPdfCommand command = new GenerateCommissionPdfCommand(
                "REP-002",
                START_DATE,
                END_DATE,
                OUTPUT_PATH
        );

        when(commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc("REP-002"))
                .thenReturn(Collections.emptyList());

        EmptyCommissionHistoryException exception = assertThrows(
                EmptyCommissionHistoryException.class,
                () -> generateCommissionPdfUseCase.execute(command)
        );

        assertEquals("No hay ganancias registradas en este período.", exception.getMessage());
        verify(commissionHistoryRepositoryPort, times(1))
                .findByCourierIdOrderByDeliveredAtDesc("REP-002");
        verifyNoInteractions(pdfGeneratorPort);
    }

    @Test
    @DisplayName("Debe lanzar EmptyCommissionHistoryException cuando solo hay pedidos PENDING y ninguno PAID")
    void shouldThrowEmptyCommissionHistoryExceptionWhenOnlyPendingOrdersExist() {
        GenerateCommissionPdfCommand command = new GenerateCommissionPdfCommand(
                COURIER_ID,
                START_DATE,
                END_DATE,
                OUTPUT_PATH
        );

        List<CommissionHistoryItem> onlyPending = List.of(
                new CommissionHistoryItem(
                        "ORD-001",
                        LocalDateTime.of(2026, 10, 10, 14, 15),
                        new BigDecimal("2500.00"),
                        PaymentStatus.PENDING
                )
        );

        when(commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc(COURIER_ID))
                .thenReturn(onlyPending);

        EmptyCommissionHistoryException exception = assertThrows(
                EmptyCommissionHistoryException.class,
                () -> generateCommissionPdfUseCase.execute(command)
        );

        assertEquals("No hay ganancias registradas en este período.", exception.getMessage());
        verify(commissionHistoryRepositoryPort, times(1))
                .findByCourierIdOrderByDeliveredAtDesc(COURIER_ID);
        verifyNoInteractions(pdfGeneratorPort);
    }

    @Test
    @DisplayName("Debe capturar el fallo del generador de PDF y lanzar PdfGenerationException controlada")
    void shouldCatchGeneratorFailureAndThrowControlledPdfGenerationException() {
        GenerateCommissionPdfCommand command = new GenerateCommissionPdfCommand(
                COURIER_ID,
                OUTPUT_PATH
        );

        List<CommissionHistoryItem> commissions = List.of(
                new CommissionHistoryItem(
                        "ORD-101",
                        LocalDateTime.of(2026, 10, 10, 14, 15),
                        new BigDecimal("1500.00"),
                        PaymentStatus.PAID
                )
        );

        when(commissionHistoryRepositoryPort.findByCourierIdOrderByDeliveredAtDesc(COURIER_ID))
                .thenReturn(commissions);

        RuntimeException diskWriteFailure = new RuntimeException("Error de permisos o espacio insuficiente en disco");
        doThrow(diskWriteFailure)
                .when(pdfGeneratorPort)
                .generateCommissionSummaryPdf(
                        eq(COURIER_ID),
                        eq(COURIER_ID),
                        eq(null),
                        eq(null),
                        eq(commissions),
                        any(BigDecimal.class),
                        eq(OUTPUT_PATH)
                );

        PdfGenerationException controlledException = assertThrows(
                PdfGenerationException.class,
                () -> generateCommissionPdfUseCase.execute(command)
        );

        assertEquals("Hubo un problema al generar el PDF. Intente nuevamente.", controlledException.getMessage());
        assertEquals(diskWriteFailure, controlledException.getCause());

        verify(commissionHistoryRepositoryPort, times(1))
                .findByCourierIdOrderByDeliveredAtDesc(COURIER_ID);
        verify(pdfGeneratorPort, times(1))
                .generateCommissionSummaryPdf(
                        eq(COURIER_ID),
                        eq(COURIER_ID),
                        eq(null),
                        eq(null),
                        eq(commissions),
                        eq(new BigDecimal("1500.00")),
                        eq(OUTPUT_PATH)
                );
    }
}
