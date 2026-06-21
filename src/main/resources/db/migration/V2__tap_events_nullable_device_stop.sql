-- Allow null device_id and stop_id for MANUAL tap-out events (e.g. trip expiry)
ALTER TABLE yugo_trip.tap_events ALTER COLUMN device_id DROP NOT NULL;
ALTER TABLE yugo_trip.tap_events ALTER COLUMN stop_id DROP NOT NULL;
