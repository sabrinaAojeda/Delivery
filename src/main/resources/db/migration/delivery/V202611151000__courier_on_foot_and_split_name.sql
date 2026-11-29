-- Nombre y apellido se guardan juntos como "Nombre Apellido" (hasta 50 + 1 + 50 caracteres)
ALTER TABLE couriers
    MODIFY COLUMN full_name VARCHAR(120) NULL;

-- Nueva opción de reparto "A pie" (ON_FOOT): sin patente, igual que Bicycle
ALTER TABLE couriers DROP CHECK chk_couriers_vehicle_type;
ALTER TABLE couriers DROP CHECK chk_couriers_plate_required;

ALTER TABLE couriers
    ADD CONSTRAINT chk_couriers_vehicle_type CHECK (
        vehicle_type IN ('BICYCLE', 'MOTORCYCLE', 'CAR', 'ON_FOOT')
    ),
    ADD CONSTRAINT chk_couriers_plate_required CHECK (
        (vehicle_type IN ('BICYCLE', 'ON_FOOT') AND license_plate IS NULL) OR
        (vehicle_type IN ('MOTORCYCLE', 'CAR') AND license_plate IS NOT NULL)
    );
