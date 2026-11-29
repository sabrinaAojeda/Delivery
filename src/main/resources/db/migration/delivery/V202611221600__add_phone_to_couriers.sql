-- El teléfono se pedía al registrar pero nunca se guardaba; ahora se persiste para poder editarlo.
ALTER TABLE couriers
    ADD COLUMN phone VARCHAR(15) NULL;
