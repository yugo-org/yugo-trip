-- Drop operator_shifts table (replaced by vehicle_trips)
DROP TABLE IF EXISTS operator_shifts;

-- Rename operatorId → driverId on operator_assignments, add conductorId
ALTER TABLE operator_assignments
    RENAME COLUMN operator_id TO driver_id;

ALTER TABLE operator_assignments
    ADD COLUMN IF NOT EXISTS conductor_id UUID,
    DROP COLUMN IF EXISTS assignment_type;

-- Rename operatorId → driverId on vehicle_trips, add conductorId, drop scheduled_start
ALTER TABLE vehicle_trips
    RENAME COLUMN operator_id TO driver_id;

ALTER TABLE vehicle_trips
    ADD COLUMN IF NOT EXISTS conductor_id UUID,
    DROP COLUMN IF EXISTS scheduled_start;

-- Drop fare_adjustments table (unused)
DROP TABLE IF EXISTS fare_adjustments;
