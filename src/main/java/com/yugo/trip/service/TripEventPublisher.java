package com.yugo.trip.service;

import com.yugo.trip.dto.event.TripCompletedEvent;
import com.yugo.trip.dto.event.TripStartedEvent;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.entity.TripAuditLog;
import com.yugo.trip.entity.enums.AuditAction;
import com.yugo.trip.repository.TripAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TripEventPublisher {
    private final ApplicationEventPublisher applicationEventPublisher;
    private final TripAuditLogRepository auditLogRepo;

    public void publishTripStarted(Trip trip) {
        applicationEventPublisher.publishEvent(
                new TripStartedEvent(trip.getId(), trip.getUserId())
        );
    }

    public void publishTripAbandoned(Trip trip) {
        TripCompletedEvent event = new TripCompletedEvent(
                trip.getId(),
                trip.getUserId(),
                trip.getDiscountedFare(),
                Instant.now()
        );

        applicationEventPublisher.publishEvent(event);
        auditLogRepo.save(TripAuditLog.builder()
                .tripId(trip.getId())
                .action(AuditAction.TRIP_ABANDONED)
                .performedBy(UUID.fromString("system"))
                .newValue("{\"status\":\"ABANDONED\"}")
                .build());
    }
    public void publishTripCompleted(TripCompletedEvent event) {
        applicationEventPublisher.publishEvent(event);
        auditLogRepo.save(convertToAuditLog(event));
    }
    public void publishTripExpired(Trip trip, TripCompletedEvent tripCompletedEvent) {
        TripCompletedEvent event = new TripCompletedEvent(
                trip.getId(),
                trip.getUserId(),
                trip.getDiscountedFare(),
                Instant.now()
        );

        applicationEventPublisher.publishEvent(event);
        auditLogRepo.save(TripAuditLog.builder()
                .tripId(trip.getId())
                .action(AuditAction.TRIP_EXPIRED)
                .performedBy(UUID.fromString("system"))
                .newValue("{\"status\":\"EXPIRED\"}")
                .build());
    }

    private TripAuditLog convertToAuditLog(TripCompletedEvent event) {
        return TripAuditLog.builder()
                .tripId(event.tripId())
                .action(AuditAction.TRIP_COMPLETED)
                .performedBy(event.userId())
                .newValue(String.format(
                        "{\"fare\":%.2f,\"timestamp\":\"%s\"}",
                        event.finalFare(),
                        event.completedAt()
                ))
                .build();
    }
}