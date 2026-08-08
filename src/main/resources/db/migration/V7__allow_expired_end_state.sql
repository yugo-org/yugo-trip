-- expireTrip() writes EXPIRED, but valid_end_state only allowed
-- COMPLETED/CANCELLED/ABANDONED. The insert failed after the wallet had already been
-- charged, so the trip stayed STARTED and the scheduler re-charged it every 10 minutes.
ALTER TABLE yugo_trip.trips DROP CONSTRAINT IF EXISTS valid_end_state;
ALTER TABLE yugo_trip.trips ADD CONSTRAINT valid_end_state CHECK (
    status = 'STARTED'
    OR (status IN ('COMPLETED','CANCELLED','ABANDONED','EXPIRED','FAILED')
        AND completed_at IS NOT NULL)
);
