package org.jala.edu.delivery.application.usecase;

import org.jala.edu.core.domain.exception.ConflictException;
import org.jala.edu.core.domain.exception.NotFoundException;
import org.jala.edu.delivery.application.dto.AssignedOrderAddressQuery;
import org.jala.edu.delivery.application.port.DeliveryAssignmentRepositoryPort;
import org.jala.edu.delivery.application.port.out.OrderDetailsRepositoryPort;
import org.jala.edu.delivery.domain.model.DeliveryAssignment;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GetAssignedOrderAddressesUseCase {

    private final DeliveryAssignmentRepositoryPort assignmentPort;
    private final OrderDetailsRepositoryPort orderDetailsPort;

    public GetAssignedOrderAddressesUseCase(
            DeliveryAssignmentRepositoryPort assignmentPort,
            OrderDetailsRepositoryPort orderDetailsPort) {
        this.assignmentPort = assignmentPort;
        this.orderDetailsPort = orderDetailsPort;
    }

    public OrderAddressDetails execute(AssignedOrderAddressQuery query) {
        if (query == null || query.orderId() == null || query.orderId().isBlank() ||
                query.courierId() == null || query.courierId().isBlank()) {
            throw new IllegalArgumentException("Los IDs de pedido y repartidor son obligatorios");
        }

        DeliveryAssignment assignment = assignmentPort.findActiveByOrderId(query.orderId())
                .orElseThrow(() -> new NotFoundException("El pedido no tiene una asignación"));

        if (!query.courierId().equals(assignment.getCourierId())) {
            throw new ConflictException("No tienes permiso para ver este pedido");
        }

        List<String> validStates = List.of("ASSIGNED", "PICKED_UP", "IN_TRANSIT");
        if (!validStates.contains(assignment.getCurrentStatus())) {
            throw new ConflictException("El pedido no está en un estado válido para consultar sus direcciones");
        }

        OrderAddressDetails details = orderDetailsPort.findAddressDetailsByOrderId(query.orderId())
                .orElseThrow(() -> new NotFoundException("No se encontraron los detalles del pedido"));
        if (!query.orderId().equals(details.orderId())) {
            throw new NotFoundException("Los detalles no corresponden al pedido consultado");
        }
        return details;
    }
}
