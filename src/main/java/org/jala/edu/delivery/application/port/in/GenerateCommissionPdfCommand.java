package org.jala.edu.delivery.application.port.in;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Objects;

public record GenerateCommissionPdfCommand(
        String courierId,
        String courierName,
        LocalDate startDate,
        LocalDate endDate,
        Path outputPath
) {

    public GenerateCommissionPdfCommand {
        if (courierId == null || courierId.isBlank()) {
            throw new IllegalArgumentException("El courier_id del repartidor autenticado es obligatorio.");
        }
        Objects.requireNonNull(outputPath, "La ruta de destino del archivo PDF es obligatoria.");
        courierId = courierId.trim();
        courierName = (courierName == null || courierName.isBlank()) ? courierId : courierName.trim();
    }

    public GenerateCommissionPdfCommand(
            String courierId,
            LocalDate startDate,
            LocalDate endDate,
            Path outputPath
    ) {
        this(courierId, courierId, startDate, endDate, outputPath);
    }

    public GenerateCommissionPdfCommand(
            String courierId,
            Path outputPath
    ) {
        this(courierId, courierId, null, null, outputPath);
    }
}
