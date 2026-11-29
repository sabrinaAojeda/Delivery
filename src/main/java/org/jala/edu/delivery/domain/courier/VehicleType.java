package org.jala.edu.delivery.domain.courier;

public enum VehicleType {
    BICYCLE("Bicycle"),
    MOTORCYCLE("Motorcycle"),
    CAR("Car"),
    ON_FOOT("A pie");

    private final String label;

    VehicleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public boolean requiresLicensePlate() {
        return this == MOTORCYCLE || this == CAR;
    }
}
