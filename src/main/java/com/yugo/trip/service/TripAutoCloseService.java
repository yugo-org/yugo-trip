package com.yugo.trip.service;

import com.yugo.trip.entity.Trip;
import com.yugo.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TripAutoCloseService {

    private final TripRepository tripRepository;
    private final TripService tripService; // re-use trip closing logic
//    private final NotificationService notificationService;

    @Value("${trip.max-duration-minutes}")
    private long maxTripDurationMinutes;



    // Runs every 10 minutes for example
    @Scheduled(fixedDelay = 10 * 60 * 1000)
    public void closeExpiredTrips() {
        Instant expirationThreshold = Instant.now().minusSeconds(maxTripDurationMinutes * 60);

        List<Trip> expiredTrips = tripRepository.findActiveTripsStartedBefore(expirationThreshold);

        for (Trip trip : expiredTrips) {
            try {
                tripService.expireTrip(trip.getId());
                log.info("Auto-closed expired trip {}", trip.getId());
            } catch (Throwable e) {
                log.error("Failed to auto-close trip {}: {}", trip.getId(), e.getMessage());
            }
        }
    }
}
