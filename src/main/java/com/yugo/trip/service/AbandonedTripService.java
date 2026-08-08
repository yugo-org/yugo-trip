package com.yugo.trip.service;

import com.yugo.common.enums.TripStatus;
import com.yugo.trip.dto.request.EndTripRequest;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Closes trips nobody tapped out of.
 *
 * A rider who boards and never taps out would otherwise ride free forever and hold a
 * ticket open. Transit systems charge a maximum fare for an unresolved journey; here
 * that means ending the trip at the route's last stop, which is what the alight-stop
 * fallback already does when no GPS fix is supplied.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AbandonedTripService {

    private final TripRepository tripRepo;
    private final TripService tripService;

    /** A trip open longer than this is treated as abandoned. */
    @Value("${yugo.trip.max-journey-hours:3}")
    private long maxJourneyHours;

    @Scheduled(fixedDelay = 900_000) // every 15 minutes
    public void closeAbandonedTrips() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(maxJourneyHours));
        List<Trip> stale = tripRepo.findAllByStatus(TripStatus.STARTED).stream()
                .filter(t -> t.getStartedAt() != null && t.getStartedAt().isBefore(cutoff))
                .toList();
        if (stale.isEmpty()) return;

        for (Trip trip : stale) {
            try {
                EndTripRequest end = new EndTripRequest();
                end.setPassengerUserId(trip.getUserId());
                end.setMethod("SYSTEM");
                // No coordinates: the alight stop falls back to the route's last stop,
                // i.e. the maximum fare for the journey.
                tripService.endTrip(trip.getId(), end, trip.getUserId());
                log.info("Auto-closed abandoned trip {} (open > {}h)", trip.getId(), maxJourneyHours);
            } catch (Exception e) {
                log.warn("Could not auto-close trip {}: {}", trip.getId(), e.getMessage());
            }
        }
    }
}
