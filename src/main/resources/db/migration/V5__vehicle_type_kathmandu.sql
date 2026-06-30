ALTER TABLE vehicles DROP CONSTRAINT IF EXISTS vehicles_vehicle_type_check;

ALTER TABLE vehicles
    ADD CONSTRAINT vehicles_vehicle_type_check
    CHECK (vehicle_type IN ('BUS', 'HIACE', 'MICROBUS', 'TEMPO', 'SAFA_TEMPO', 'ELECTRIC_BUS'));
