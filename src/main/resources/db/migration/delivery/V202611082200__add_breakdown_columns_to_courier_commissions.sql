-- Agregar columnas de desglose (Tarifa base, Propinas y Bono de asistencia) a courier_commissions
ALTER TABLE courier_commissions
    ADD COLUMN base_fare DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN tips_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN attendance_bonus DECIMAL(10, 2) NOT NULL DEFAULT 0.00;

-- Inicializar tarifa base con el monto de comisión existente cuando los rubros están en cero
UPDATE courier_commissions
SET base_fare = commission_amount
WHERE base_fare = 0.00 AND tips_amount = 0.00 AND attendance_bonus = 0.00;

-- Actualizar desglose para entregas de referencia (Escenarios Gherkin HU-21)
UPDATE courier_commissions c
INNER JOIN delivery_assignments a ON a.id = c.assignment_id
SET c.base_fare = 1200.00,
    c.tips_amount = 500.00,
    c.attendance_bonus = 300.00
WHERE a.order_id = 'ORD-102';

UPDATE courier_commissions c
INNER JOIN delivery_assignments a ON a.id = c.assignment_id
SET c.base_fare = 1260.00,
    c.tips_amount = 360.00,
    c.attendance_bonus = 180.00
WHERE a.order_id = 'ORD-103';
