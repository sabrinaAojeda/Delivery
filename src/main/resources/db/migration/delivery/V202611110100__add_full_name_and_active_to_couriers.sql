-- Nombre del repartidor (para listarlo por nombre) y ver el nombre en la lista de nombres
ALTER TABLE couriers
    ADD COLUMN full_name VARCHAR(50) NULL,
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
