package org.jala.edu.delivery.domain.model;

import java.util.ArrayList;
import java.util.List;

public record OrderAddressDetails(
        String orderId,
        String merchantName,
        String merchantAddress,
        String customerAddress
) {

    public OrderAddressDetails {
        merchantAddress = normalizeAddress(merchantAddress);
        customerAddress = normalizeAddress(customerAddress);
    }
    public OrderAddressDetails(
            String orderId,
            String merchantAddress,
            String customerAddress
    ) {
        this(orderId, null, merchantAddress, customerAddress);
    }

    public List<String> unavailableAddressMessages() {
        List<String> messages = new ArrayList<>();
        if (merchantAddress == null || merchantAddress.isBlank()) {
            messages.add("No está disponible la dirección del comercio de origen.");
        }
        if (customerAddress == null || customerAddress.isBlank()) {
            messages.add("No está disponible la dirección de entrega del cliente.");
        }
        return List.copyOf(messages);
    }

    private static String normalizeAddress(String address) {
        return address == null || address.isBlank() ? null : address.strip();
    }
}
