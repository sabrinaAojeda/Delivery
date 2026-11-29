package org.jala.edu.delivery.domain;

import org.jala.edu.core.domain.exception.DomainException;

public class PdfGenerationException extends DomainException {

    public static final String DEFAULT_PDF_ERROR_MESSAGE =
            "Hubo un problema al generar el PDF. Intente nuevamente.";

    public PdfGenerationException(String message) {
        super(message);
    }

    public PdfGenerationException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
