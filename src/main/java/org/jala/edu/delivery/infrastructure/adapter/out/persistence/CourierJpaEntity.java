package org.jala.edu.delivery.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jala.edu.core.infrastructure.persistence.jpa.BaseJpaEntity;
import org.jala.edu.delivery.domain.courier.AvailabilityStatus;
import org.jala.edu.delivery.domain.courier.VehicleType;

@Entity
@Table(name = "couriers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourierJpaEntity extends BaseJpaEntity {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "user_id", length = 36, nullable = false, unique = true)
    private String userId;

    @Column(name = "full_name", length = 120) private String fullName;

    @Column(name = "phone", length = 15) private String phone;

    @Column(name = "identity_number", length = 50) private String identityNumber;

    @Column(name = "active", nullable = false) private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", length = 20, nullable = false)
    private VehicleType vehicleType;

    @Column(name = "license_plate", length = 20, unique = true)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", length = 20, nullable = false)
    private AvailabilityStatus availabilityStatus;

    public CourierJpaEntity(String id, String userId, String fullName, String phone, String identityNumber,
                            VehicleType vehicleType, String licensePlate,
                            AvailabilityStatus availabilityStatus, boolean active,
                            Instant createdAt, Instant updatedAt) {
        super(createdAt, updatedAt);
        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.identityNumber = identityNumber;
        this.active = active;
        this.vehicleType = vehicleType;
        this.licensePlate = licensePlate;
        this.availabilityStatus = availabilityStatus;
    }
}
