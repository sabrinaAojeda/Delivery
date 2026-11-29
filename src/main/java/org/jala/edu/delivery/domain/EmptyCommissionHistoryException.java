package org.jala.edu.delivery.domain;

import org.jala.edu.core.domain.exception.DomainException;

public class EmptyCommissionHistoryException extends DomainException {

    public static final String EMPTY_PERIOD_EARNINGS_MESSAGE =
            "No hay ganancias registradas en este período.";
    public static final String EMPTY_HISTORY_PDF_MESSAGE =
            EMPTY_PERIOD_EARNINGS_MESSAGE;

    public EmptyCommissionHistoryException() {
        super(EMPTY_PERIOD_EARNINGS_MESSAGE);
    }

    public EmptyCommissionHistoryException(String message) {
        super(message);
    }
}
