-- Enable Extensions
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "postgis";

-- ========================================
-- 1. TRIPS TABLE
-- ========================================
CREATE TABLE trips (
                       trip_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       user_id UUID NOT NULL,                   -- FK to yugo_auth.users
                       wallet_id UUID NOT NULL,                 -- FK to yugo_wallet.wallets
                       route_id UUID NOT NULL,                  -- FK to yugo_route.routes
                       vehicle_id UUID,                         -- Reserved for smart tracking
                       start_stop_id UUID NOT NULL,             -- FK to yugo_route.stops
                       end_stop_id UUID,                        -- Set at tap-out
                       base_fare NUMERIC(8, 2) NOT NULL,        -- Before discount
                       discounted_fare NUMERIC(8, 2),           -- Final fare after discount
                       estimated_distance NUMERIC(8, 2),        -- In kilometers/meters
                       currency VARCHAR(3) DEFAULT 'NPR',       -- For future multi-currency
                       status VARCHAR(20) NOT NULL
                           CHECK (status IN ('STARTED', 'COMPLETED', 'CANCELLED', 'ABANDONED'))
                                                DEFAULT 'STARTED',
                       started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       completed_at TIMESTAMPTZ,
                       last_heartbeat TIMESTAMPTZ,
                       CONSTRAINT valid_end_state CHECK (
                           status = 'STARTED'
                               OR (status IN ('COMPLETED', 'CANCELLED', 'ABANDONED') AND completed_at IS NOT NULL)
                           )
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
                                                                               'FARE_ADJUSTMENT', 'STATUS_CHANGE', 'MANUAL_OVERRIDE','TRIP_STARTED','TRIP_COMPLETED','TRIP_CANCELLED','TRIP_ABANDONED'
                                     )),
                                 performed_by UUID,
                                 old_value JSONB,
                                 new_value JSONB,
                                 created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

-- ========================================
-- 5. INDEXES FOR PERFORMANCE
-- ========================================

-- trips
CREATE INDEX idx_trips_user_active ON trips(user_id) WHERE status = 'STARTED';
CREATE INDEX idx_trips_heartbeat ON trips(last_heartbeat) WHERE status = 'STARTED';

-- tap_events
CREATE INDEX idx_tap_events_chrono ON tap_events(recorded_at);
CREATE INDEX idx_tap_events_device ON tap_events(device_id);
CREATE INDEX idx_tap_events_geo ON tap_events USING GIST(location);

-- fare_adjustments
CREATE INDEX idx_fare_adjustments_trip ON fare_adjustments(trip_id);

-- audit logs
CREATE INDEX idx_audit_logs_trip ON trip_audit_logs(trip_id);
