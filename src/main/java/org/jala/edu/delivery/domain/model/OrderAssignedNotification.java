package org.jala.edu.delivery.domain.model;

import java.time.LocalDateTime;

public record OrderAssignedNotification(String orderId, String courierId, LocalDateTime assignedAt) {
}
