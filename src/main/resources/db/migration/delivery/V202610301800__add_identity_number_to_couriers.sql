-- Agregar la columna requerida por la entidad CourierJpaEntity
ALTER TABLE couriers
    ADD COLUMN identity_number VARCHAR(50);

-- Agregar la restricción de unicidad requerida por RegisterCourierUseCase
ALTER TABLE couriers
    ADD CONSTRAINT uq_couriers_identity_number UNIQUE (identity_number);