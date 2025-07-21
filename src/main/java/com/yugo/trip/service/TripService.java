package com.yugo.trip.service;

import com.nimbusds.jose.proc.SecurityContext;
import com.yugo.trip.client.AuthServiceClient;
import com.yugo.trip.client.WalletServiceClient;
import com.yugo.trip.config.SecurityConfig;
import com.yugo.trip.dto.event.TripCompletedEvent;
import com.yugo.trip.dto.request.*;
import com.yugo.trip.dto.response.*;
import com.yugo.trip.entity.*;
import com.yugo.trip.exception.*;
import com.yugo.trip.entity.enums.*;
import com.yugo.trip.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Pageable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class TripService {
    private final TripRepository tripRepo;
    private final TapEventRepository tapEventRepo;
    private final FareCalculatorService fareCalculator;
    private final TripMetricsService metrics;
    private final AuthServiceClient authClient;
    private final WalletServiceClient walletClient;
    private final TripAuditLogRepository auditLogRepo;
    private final TripEventPublisher eventPublisher;

    @Transactional
    public TripResponse startTrip(StartTripRequest request, UUID userId) {
        if (userId == null) {
            throw new InvalidUserException("UserId is null");
        }

        // Get Authorization header from current HTTP request
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new InvalidUserException("Cannot get request attributes");
        }
        HttpServletRequest httpRequest = attrs.getRequest();
        String authHeader = httpRequest.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new InvalidUserException("Authorization header missing or invalid");
        }

        // Validate user with authHeader
        if (!authClient.validateUser(userId, authHeader)) {
            throw new InvalidUserException("User validation failed");
        }

        // Check for existing active trip
        if (tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED).isPresent()) {
            throw new InvalidTripStateException("User has an active trip");
        }

        // Create trip
        Trip trip = Trip.builder()
                .userId(userId)
                .walletId(request.getWalletId())
                .routeId(request.getRouteId())
                .startStopId(request.getStartStopId())
                .status(TripStatus.STARTED)
                .baseFare(BigDecimal.ZERO)
                .build();

        trip = tripRepo.save(trip);
        metrics.incrementStartedTrips();

        // Record tap-in
        TapEvent tapIn = TapEvent.builder()
                .tripId(trip.getId())
                .type(TapType.IN)
                .method(TapMethod.valueOf(request.getMethod()))
                .stopId(request.getStartStopId())
                .recordedAt(Instant.now())
                .metadata(Map.of(
                        "deviceModel", "NFC-Reader-X200",
                        "locationAccuracy", 2.5
                ))
                .build();

        tapEventRepo.save(tapIn);
        eventPublisher.publishTripStarted(trip);

        return mapToResponse(trip);
    }

    // TripService.java (Updated)
    @Transactional
    public TripResponse endTrip(UUID tripId, EndTripRequest request, UUID userId) {


        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> new TripNotFoundException("Trip not found"));

        if (!trip.getUserId().equals(userId)) {
            throw new InvalidUserException("User mismatch");
        }

        if (trip.getStatus() != TripStatus.STARTED) {
            throw new InvalidTripStateException("Trip not in progress");
        }
        // Extract Authorization header like in startTrip()
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new InvalidUserException("Cannot get request attributes");
        }
        HttpServletRequest httpRequest = attrs.getRequest();
        String authHeader = httpRequest.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new InvalidUserException("Authorization header missing or invalid");
        }

// Now call with token
        UserType userType = authClient.getUserType(userId, authHeader);


        // Calculate fare
        FareCalculationResponse fare = fareCalculator.calculateFare(
                trip.getRouteId(),
                trip.getStartStopId(),
                request.getEndStopId(),
                userType
        );

        // Update trip
        trip.setEndStopId(request.getEndStopId());
        trip.setBaseFare(fare.getBaseFare());
        trip.setDiscountedFare(fare.getFinalFare());
        trip.setStatus(TripStatus.COMPLETED);
        trip.setCompletedAt(Instant.now());
        tripRepo.save(trip);

        // Charge wallet
        walletClient.deductFare(
                userId,
                fare.getFinalFare(),
                String.format("Trip %s completed", tripId)

        );

        // Record tap-out
        tapEventRepo.save(TapEvent.builder()
                .tripId(tripId)
                .type(TapType.OUT)
                .method(TapMethod.valueOf(request.getMethod()))
                .stopId(request.getEndStopId())
                .recordedAt(Instant.now())
                .build());

        // Audit log
        auditLogRepo.save(TripAuditLog.builder()
                .tripId(tripId)
                .action(AuditAction.TRIP_COMPLETED)
                .performedBy(userId)
                .newValue(String.format(
                        "{\"fare\":%.2f,\"discount\":%.2f}",
                        fare.getFinalFare(),
                        fare.getDiscountAmount()
                ))
                .build());

        eventPublisher.publishTripCompleted(
                new TripCompletedEvent(
                        trip.getId(),
                        userId,
                        fare.getFinalFare(),
                        Instant.now()
                )
        );
        return mapToResponse(trip);
    }

    @Transactional
    public Page<TripResponse> getAllTrips(Pageable pageable) {
        return tripRepo.findAll(pageable).map(this::mapToResponse);

    }
    @Transactional
    public TripResponse getActiveTrip(UUID userId) {
        Trip trip = tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED)
                .orElseThrow(() -> new TripNotFoundException("No active trip found for user"));

        return mapToResponse(trip);
    }

    private TripResponse mapToResponse(Trip trip) {
        return TripResponse.builder()
                .tripId(trip.getId())
                .status(trip.getStatus().name())
                .baseFare(trip.getBaseFare())
                .discountedFare(trip.getDiscountedFare())
                .startedAt(trip.getStartedAt())
                .completedAt(trip.getCompletedAt())
                .build();
    }
}