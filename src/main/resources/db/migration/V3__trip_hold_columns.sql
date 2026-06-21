-- Offline hold token support: batch sync idempotency + hold reference + debt tracking
ALTER TABLE trips
    ADD COLUMN hold_id          UUID,
    ADD COLUMN client_trip_uuid UUID UNIQUE,
    ADD COLUMN owed_amount      NUMERIC(8, 2) NOT NULL DEFAULT 0.00;

CREATE INDEX idx_trips_hold      ON trips(hold_id) WHERE hold_id IS NOT NULL;
CREATE INDEX idx_trips_client_id ON trips(client_trip_uuid) WHERE client_trip_uuid IS NOT NULL;
