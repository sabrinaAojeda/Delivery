package org.jala.edu.delivery.infrastructure.adapter.in.ui;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import org.jala.edu.delivery.domain.courier.CourierValidator;

/** Filtros de escritura: rechazan caracteres inválidos mientras se tipea o pega, y avisan con un mensaje. */
final class CourierFieldFilters {

    private CourierFieldFilters() {}

    /** Campo de nombre o apellido; {@code label} es "Nombre" o "Apellido". */
    static void nameField(TextField field, String label, Consumer<String> onReject) {
        UnaryOperator<TextFormatter.Change> filter = change -> {
            if (!change.isContentChange()) {
                return change;
            }
            String text = change.getControlNewText();
            if (!text.matches("^[\\p{L} '\\-]*$")) {
                onReject.accept("Campo \"" + label + "\": solo puede contener letras");
                return null;
            }
            if (text.length() > CourierValidator.NAME_MAX) {
                onReject.accept("Campo \"" + label + "\": máximo " + CourierValidator.NAME_MAX + " caracteres");
                return null;
            }
            return change;
        };
        field.setTextFormatter(new TextFormatter<>(filter));
    }

    static void digitsField(TextField field, String formatMessage, String lengthMessage, int max,
                            Consumer<String> onReject) {
        UnaryOperator<TextFormatter.Change> filter = change -> {
            if (!change.isContentChange()) {
                return change;
            }
            String text = change.getControlNewText();
            if (!text.matches("^[0-9]*$")) {
                onReject.accept(formatMessage);
                return null;
            }
            if (text.length() > max) {
                onReject.accept(lengthMessage);
                return null;
            }
            return change;
        };
        field.setTextFormatter(new TextFormatter<>(filter));
    }

    static void phoneField(TextField field, Consumer<String> onReject) {
        digitsField(field, CourierValidator.PHONE_FORMAT_MESSAGE, CourierValidator.PHONE_LENGTH_MESSAGE,
                CourierValidator.PHONE_MAX, onReject);
    }

    static void identityNumberField(TextField field, Consumer<String> onReject) {
        digitsField(field,
                "Campo \"Número de Identidad\": solo puede contener números",
                "Campo \"Número de Identidad\": máximo " + CourierValidator.IDENTITY_MAX + " dígitos",
                CourierValidator.IDENTITY_MAX, onReject);
    }

    static void licensePlateField(TextField field, Consumer<String> onReject) {
        UnaryOperator<TextFormatter.Change> filter = change -> {
            if (!change.isContentChange()) {
                return change;
            }
            String text = change.getControlNewText();
            if (!text.matches("^[A-Za-z0-9]*$")) {
                onReject.accept(CourierValidator.PLATE_FORMAT_MESSAGE);
                return null;
            }
            if (text.length() > CourierValidator.PLATE_MAX) {
                onReject.accept(CourierValidator.PLATE_LENGTH_MESSAGE);
                return null;
            }
            return change;
        };
        field.setTextFormatter(new TextFormatter<>(filter));
    }
}
