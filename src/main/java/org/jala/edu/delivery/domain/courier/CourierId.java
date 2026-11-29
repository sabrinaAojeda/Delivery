package org.jala.edu.delivery.domain.courier;

import java.util.Objects;
import java.util.UUID;

public record CourierId(UUID value) {
    public CourierId {
        Objects.requireNonNull(value, "Courier id cannot be null");
    }
    public static CourierId newId() {
        return new CourierId(UUID.randomUUID());
    }
    public static CourierId of(String value) {
        return new CourierId(UUID.fromString(value));
    }
    @Override
    public String toString() {
        return value.toString();
    }
}
