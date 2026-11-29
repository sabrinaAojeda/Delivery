package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import org.jala.edu.delivery.application.port.out.OrderDetailsRepositoryPort;
import org.jala.edu.delivery.domain.model.OrderAddressDetails;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
public class InMemoryOrderDetailsAdapter implements OrderDetailsRepositoryPort {

  // Simulamos los pedidos con sus direcciones
  private final Map<String, OrderAddressDetails> db = Map.of(
      "ORD-001", new OrderAddressDetails("ORD-001", "Pizza Hut, Av. Principal 123", "Calle Los Notros 123"),
      "ORD-002", new OrderAddressDetails("ORD-002", "Burger King, Calle Falsa 456", "Calle Fagnano 890"),
      "ORD-003", new OrderAddressDetails("ORD-003", "Bembos, Plaza Central", "Ruta 3 Km 4")
  );

  @Override
  public Optional<OrderAddressDetails> findAddressDetailsByOrderId(String orderId) {
    return Optional.ofNullable(db.get(orderId));
  }
}
