-- Extensions are created by the centralized database bootstrap.

-- ========================================
-- 1. TRIPS TABLE
-- ========================================
CREATE TABLE trips (
                       trip_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       user_id UUID NOT NULL,                   -- FK to yugo_auth.users
                       wallet_id UUID,                 -- FK to yugo_wallet.wallets
                       route_id UUID NOT NULL,                  -- FK to yugo_route.routes
                       vehicle_id UUID,                         -- Reserved for smart tracking
                       start_stop_id UUID NOT NULL,             -- FK to yugo_route.stops
                       end_stop_id UUID,                        -- Set at tap-out
                       base_fare NUMERIC(8, 2) NOT NULL,        -- Before discount
                       discounted_fare NUMERIC(8, 2),           -- Final fare after discount
                       estimated_distance NUMERIC(8, 2),        -- In kilometers/meters
                       currency VARCHAR(3) DEFAULT 'NPR',       -- For future multi-currency
                       status VARCHAR(20) NOT NULL
                           CHECK (status IN ('STARTED', 'COMPLETED', 'CANCELLED', 'ABANDONED','EXPIRED','FAILED')),
                       started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       completed_at TIMESTAMPTZ,
                       last_heartbeat TIMESTAMPTZ,
                       CONSTRAINT valid_end_state CHECK (
                           status = 'STARTED'
                               OR (status IN ('COMPLETED', 'CANCELLED', 'ABANDONED') AND completed_at IS NOT NULL)
                           )
);

CREATE TABLE vehicle_trips (
                               vehicle_trip_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               vehicle_id UUID NOT NULL,
                               route_id UUID NOT NULL, -- From yugo_route.routes
                               assignment_id UUID,     -- Optional: Link to the driver/conductor assignment
                               scheduled_start TIMESTAMPTZ,
                               actual_start TIMESTAMPTZ NOT NULL,
                               actual_end TIMESTAMPTZ,
                               status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' CHECK (
                                   status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'SKIPPED')
                                   ),
                               operator_id UUID,
                               current_stop_id UUID,
                               next_stop_id UUID,
                               last_updated TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               notes TEXT,
                               created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

-- Optional indexes for performance
CREATE INDEX idx_vehicle_trips_vehicle ON vehicle_trips(vehicle_id);
CREATE INDEX idx_vehicle_trips_route ON vehicle_trips(route_id);
CREATE INDEX idx_vehicle_trips_status ON vehicle_trips(status);
CREATE INDEX idx_vehicle_trips_schedule ON vehicle_trips(scheduled_start);
CREATE INDEX IF NOT EXISTS idx_vehicle_trips_active ON vehicle_trips(vehicle_id, operator_id) WHERE status = 'IN_PROGRESS';
CREATE INDEX IF NOT EXISTS idx_vehicle_trips_vehicle_status ON vehicle_trips(vehicle_id, status);
CREATE INDEX IF NOT EXISTS idx_vehicle_trips_operator_status ON vehicle_trips(operator_id, status);

ALTER TABLE vehicle_trips
    ADD CONSTRAINT valid_completed_trip CHECK (
        status != 'COMPLETED' OR actual_end IS NOT NULL
    ),
    ADD CONSTRAINT valid_in_progress CHECK (
        status != 'IN_PROGRESS' OR actual_end IS NULL
    );


-- ========================================
-- 2. TAP EVENTS TABLE
-- ========================================
CREATE TABLE tap_events (
                            tap_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            trip_id UUID NOT NULL REFERENCES trips(trip_id) ON DELETE CASCADE,
                            type VARCHAR(10) NOT NULL CHECK (type IN ('IN', 'OUT')),
                            method VARCHAR(10) NOT NULL CHECK (method IN ('NFC', 'QR', 'MANUAL')),
                            stop_id UUID NOT NULL,                       -- FK to yugo_route.stops
                            device_id UUID NOT NULL,
                            location GEOGRAPHY(POINT, 4326),
                            recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            metadata JSONB,

    -- Constraints
                            CONSTRAINT unique_tap_per_trip UNIQUE (trip_id, type) DEFERRABLE INITIALLY DEFERRED,
                            CONSTRAINT valid_device_id CHECK (method != 'NFC' OR device_id IS NOT NULL)
);

-- ========================================
-- 3. FARE ADJUSTMENTS TABLE
-- ========================================
CREATE TABLE fare_adjustments (
                                  adjustment_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  trip_id UUID NOT NULL REFERENCES trips(trip_id) ON DELETE CASCADE,
                                  type VARCHAR(20) NOT NULL
                                      CHECK (type IN ('DISCOUNT', 'PENALTY', 'ROUTE_CHANGE')),
                                  amount NUMERIC(8, 2) NOT NULL,
                                  reason TEXT,
                                  applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ========================================
-- 4. TRIP AUDIT LOGS TABLE (NEW)
-- ========================================
CREATE TABLE trip_audit_logs (
                                 log_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 trip_id UUID REFERENCES trips(trip_id),
                                 action VARCHAR(20) NOT NULL CHECK (action IN (
                                                                               'FARE_ADJUSTMENT', 'STATUS_CHANGE', 'MANUAL_OVERRIDE','TRIP_STARTED','TRIP_COMPLETED','TRIP_CANCELLED','TRIP_ABANDONED','TRIP_EXPIRED'
                                     )),
                                 performed_by UUID,
                                 old_value JSONB,
                                 new_value JSONB,
                                 created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);


-- ========================
-- VEHICLES TABLE
-- ========================
CREATE TABLE vehicles (
                          vehicle_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          registration_number TEXT UNIQUE NOT NULL,
                          vehicle_type VARCHAR(20) NOT NULL CHECK (vehicle_type IN (
                                                                                    'BUS', 'MINIBUS', 'ELECTRIC_BUS', 'VAN', 'MINIVAN'
                              )),
                          make TEXT,
                          model TEXT,
                          year INT,
                          capacity INT NOT NULL CHECK (capacity > 0),
                          fuel_type VARCHAR(20) CHECK (fuel_type IN (
                                                                     'DIESEL', 'PETROL', 'ELECTRIC', 'HYBRID', 'CNG'
                              )),
                          status VARCHAR(20) DEFAULT 'AVAILABLE' CHECK (status IN (
                                                                                   'AVAILABLE', 'IN_MAINTENANCE', 'OUT_OF_SERVICE', 'DECOMMISSIONED'
                              )),
                          last_maintenance_date DATE,
                          next_maintenance_date DATE,
                          current_assignment_id UUID,
                          created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
    -- Do NOT add FK to operator_assignments here, use app-level linkage
);

ALTER TABLE vehicle_trips
    ADD CONSTRAINT fk_vehicle_trips_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id) ON DELETE CASCADE;
-- ========================
-- OPERATOR ASSIGNMENTS TABLE
-- ========================
CREATE TABLE operator_assignments (
                                      assignment_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                      operator_id UUID NOT NULL, -- SOFT REFERENCE to yugo_auth.operators
                                      vehicle_id UUID NOT NULL REFERENCES vehicles(vehicle_id) ON DELETE CASCADE,
                                      assignment_type VARCHAR(20) NOT NULL CHECK (assignment_type IN (
                                                                                                      'DRIVER', 'CONDUCTOR', 'SUPERVISOR'
                                          )),
                                      start_time TIMESTAMPTZ NOT NULL,
                                      end_time TIMESTAMPTZ,
                                      status VARCHAR(20) DEFAULT 'SCHEDULED' CHECK (status IN (
                                                                                               'SCHEDULED', 'ACTIVE', 'COMPLETED', 'CANCELLED'
                                          )),
                                      route_id UUID, -- optional
                                      notes TEXT,
                                      created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE operator_shifts (
                                 shift_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 operator_id UUID NOT NULL, -- Soft reference
                                 start_time TIMESTAMPTZ NOT NULL,
                                 end_time TIMESTAMPTZ NOT NULL,
                                 status VARCHAR(20) DEFAULT 'SCHEDULED' CHECK (status IN (
                                                                                          'SCHEDULED', 'IN_PROGRESS', 'COMPLETED'
                                     )),
                                 created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);


-- ========================================
-- 5. INDEXES FOR PERFORMANCE
-- ========================================

-- ========================================
-- 1. TRIPS TABLE Indexes & Constraints
-- ========================================

-- Optimize queries filtering by user and active trips
CREATE INDEX IF NOT EXISTS idx_trips_user_active ON trips(user_id) WHERE status = 'STARTED';

-- Quickly find active trips with heartbeat (for trip tracking)
CREATE INDEX IF NOT EXISTS idx_trips_heartbeat ON trips(last_heartbeat) WHERE status = 'STARTED';

-- Optional: Index on route_id for route-based trip queries
CREATE INDEX IF NOT EXISTS idx_trips_route ON trips(route_id);

-- Optional: Index on vehicle_id if used in queries frequently
CREATE INDEX IF NOT EXISTS idx_trips_vehicle ON trips(vehicle_id);

-- ========================================
-- 2. TAP EVENTS TABLE Indexes
-- ========================================

-- Order tap events chronologically
CREATE INDEX IF NOT EXISTS idx_tap_events_chrono ON tap_events(recorded_at);

-- Lookup by device for device-specific events
CREATE INDEX IF NOT EXISTS idx_tap_events_device ON tap_events(device_id);

-- Spatial index for geo queries on location column
CREATE INDEX IF NOT EXISTS idx_tap_events_geo ON tap_events USING GIST(location);

-- Enforce uniqueness of one IN and one OUT tap per trip
-- Already enforced by UNIQUE CONSTRAINT (trip_id, type)

-- ========================================
-- 3. FARE ADJUSTMENTS TABLE Indexes
-- ========================================

-- Lookup fare adjustments by trip
CREATE INDEX IF NOT EXISTS idx_fare_adjustments_trip ON fare_adjustments(trip_id);

-- ========================================
-- 4. TRIP AUDIT LOGS TABLE Indexes
-- ========================================

-- Audit log queries by trip_id
CREATE INDEX IF NOT EXISTS idx_audit_logs_trip ON trip_audit_logs(trip_id);

-- Optional: Index on performed_by for user/auditor tracking
CREATE INDEX IF NOT EXISTS idx_audit_logs_performed_by ON trip_audit_logs(performed_by);

-- ========================================
-- 5. VEHICLES TABLE Indexes
-- ========================================

-- Look up vehicles by registration_number (already unique)
-- Optional index on status to filter available vehicles
CREATE INDEX IF NOT EXISTS idx_vehicles_status ON vehicles(status);

-- Optional: Index on vehicle_type for filtering by type
CREATE INDEX IF NOT EXISTS idx_vehicles_type ON vehicles(vehicle_type);

-- ========================================
-- 6. OPERATOR ASSIGNMENTS TABLE Indexes
-- ========================================

-- Soft FK operator_id will be queried often
CREATE INDEX IF NOT EXISTS idx_operator_assignments_operator ON operator_assignments(operator_id);

-- Fast lookups by vehicle
CREATE INDEX IF NOT EXISTS idx_operator_assignments_vehicle ON operator_assignments(vehicle_id);

-- Time-based queries (active assignments)
CREATE INDEX IF NOT EXISTS idx_operator_assignments_start_end ON operator_assignments(start_time, end_time);

-- Optional index on status for filtering active assignments
CREATE INDEX IF NOT EXISTS idx_operator_assignments_status ON operator_assignments(status);

-- ========================================
-- 7. OPERATOR SHIFTS TABLE Indexes
-- ========================================

CREATE INDEX IF NOT EXISTS idx_operator_shifts_operator ON operator_shifts(operator_id);

CREATE INDEX IF NOT EXISTS idx_operator_shifts_time ON operator_shifts(start_time, end_time);

CREATE INDEX IF NOT EXISTS idx_operator_shifts_status ON operator_shifts(status);
