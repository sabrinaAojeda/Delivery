package org.jala.edu.delivery.domain;

import java.util.Locale;

public enum PaymentStatus {
    PAID("Pagado"),
    PENDING("Pendiente");

    private final String displayLabel;

    PaymentStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String displayLabel() {
        return displayLabel;
    }

    public static PaymentStatus fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("El código de estado de pago no puede ser nulo ni vacío.");
        }
        return PaymentStatus.valueOf(code.trim().toUpperCase(Locale.ROOT));
    }
}
