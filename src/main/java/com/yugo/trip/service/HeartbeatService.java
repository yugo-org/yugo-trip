package com.yugo.trip.service;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.entity.enums.AuditAction;
import com.yugo.trip.entity.enums.TripStatus;
import com.yugo.trip.entity.TripAuditLog;
import com.yugo.trip.repository.TripAuditLogRepository;
import com.yugo.trip.repository.TripRepository;
import com.yugo.trip.service.TripEventPublisher;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HeartbeatService {
    private final TripRepository tripRepo;
    private final TripAuditLogRepository auditLogRepo;
    private final TripEventPublisher eventPublisher;

    @Scheduled(fixedRate = 300000) // 5 minutes
    @Transactional
    public void checkAbandonedTrips() {
        List<Trip> abandoned = tripRepo.findAbandonedTrips(
                TripStatus.STARTED,
                Instant.now().minus(30, ChronoUnit.MINUTES)
        );

        abandoned.forEach(trip -> {
            trip.setStatus(TripStatus.ABANDONED);
            tripRepo.save(trip);

            // Add this new method to TripEventPublisher:
            eventPublisher.publishTripAbandoned(trip);
        });
    }
}
