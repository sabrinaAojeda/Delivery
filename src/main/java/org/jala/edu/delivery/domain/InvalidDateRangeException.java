package org.jala.edu.delivery.domain;

import org.jala.edu.core.domain.exception.DomainException;

public class InvalidDateRangeException extends DomainException {

    public static final String END_DATE_BEFORE_START_DATE_MESSAGE =
            "La fecha de fin no puede ser menor a la fecha de inicio";
    public static final String START_DATE_AFTER_END_DATE_MESSAGE =
            "La fecha inicial no puede ser mayor que la fecha final.";
    public static final String FUTURE_DATE_NOT_ALLOWED_MESSAGE =
            "No se permite seleccionar una fecha posterior a la fecha actual";

    public InvalidDateRangeException() {
        super(END_DATE_BEFORE_START_DATE_MESSAGE);
    }

    public InvalidDateRangeException(String message) {
        super(message);
    }
}
