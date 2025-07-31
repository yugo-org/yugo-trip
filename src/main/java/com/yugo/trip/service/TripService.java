package com.yugo.trip.service;

import com.yugo.common.dto.route.RouteStopResponse;
import com.yugo.common.dto.wallet.WalletDTO;
import com.yugo.common.enums.UserType;
import com.yugo.common.dto.token.TokenRequest;
import com.yugo.trip.client.AuthServiceClient;
import com.yugo.trip.client.TokenServiceClient;
import com.yugo.trip.client.WalletServiceClient;
import com.yugo.trip.dto.event.TripCompletedEvent;
import com.yugo.trip.dto.request.*;
import com.yugo.trip.dto.response.*;
import com.yugo.trip.entity.*;
import com.yugo.trip.exception.*;
import com.yugo.trip.entity.enums.*;
import com.yugo.trip.repository.*;
import com.yugo.common.dto.route.StopResponse;
import com.yugo.common.dto.route.FareCalculation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.crossstore.ChangeSetPersister;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Pageable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.yugo.trip.client.RouteServiceClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class TripService {
    private final TripRepository tripRepo;
    private final TapEventRepository tapEventRepo;
    private final TripMetricsService metrics;
    private final AuthServiceClient authClient;
    private final WalletServiceClient walletClient;
    private final TripAuditLogRepository auditLogRepo;
    private final TripEventPublisher eventPublisher;
    private final RouteServiceClient routeClient;
    private final TokenServiceClient tokenClient;



    @Value("${trip.max-duration-minutes}")
    private long maxTripDurationMinutes;


    @Transactional
    public TripResponse startTrip(StartTripRequest request, UUID userId) throws InvalidTapException {
        if (userId == null) {
            throw new InvalidUserException("UserId is null");
        }

        // Get Authorization header from current HTTP request
        String authHeader = extractBearerToken();


        // Validate user with authHeader
        if (!authClient.validateUser(userId, authHeader)) {
            throw new InvalidUserException("User validation failed");
        }

        // Check for existing active trip
        if (tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED).isPresent()) {
            throw new InvalidTripStateException("User has an active trip");
        }

//        StopResponse nearestStop = routeClient.getNearestStop(
//                request.getLat(), request.getLon(), request.getRouteId());

        WalletDTO walletDTO = walletClient.getWallet(userId);

        Trip trip = Trip.builder()
                .userId(userId)
                .walletId(walletDTO.getId())
                .routeId(request.getRouteId())
//                .startStopId(nearestStop.getStopId())
                .startStopId(request.getStartStopId())
                .status(TripStatus.STARTED)
                .baseFare(BigDecimal.ZERO)
                .build();


        trip = tripRepo.save(trip);
        metrics.incrementStartedTrips();

        TapMethod method;
        try {
            method = TapMethod.valueOf(request.getMethod());
        } catch (IllegalArgumentException e) {
            throw new InvalidTapException("Unknown tap method: " + request.getMethod());
        }
        if (method == TapMethod.NFC) {
            // Validate device
            var device = tokenClient.getDevice(request.getDeviceId());
            if (!device.isActive()) {
                throw new InvalidTapException("Inactive or invalid NFC tap device");
            }

            // Validate token from mobile
            var validationResult = tokenClient.validateToken(
                    TokenRequest.builder()
                        .token(request.getToken())       // you may need to add token field to StartTripRequest
                        .deviceId(request.getDeviceId())
                        .userId(userId.toString())
                        .build());

            if (!"Token Validated Successfully".equals(validationResult.getMessage())) {
                throw new InvalidTapException("Invalid or expired token");
            }
        }

        if (request.getDeviceId() == null || request.getDeviceId().toString().isBlank()) {
            throw new IllegalArgumentException("deviceId is required ");
        }


        // Record tap-in
        TapEvent tapIn = TapEvent.builder()
                .tripId(trip.getId())
                .type(TapType.IN)
                .method(method)
                .deviceId(request.getDeviceId())
//                .stopId(nearestStop.getStopId())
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
    public TripResponse endTrip(UUID tripId, EndTripRequest request, UUID userId) throws InvalidTapException {


        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> new TripNotFoundException("Trip not found"));

        if (!trip.getUserId().equals(userId)) {
            throw new InvalidUserException("User mismatch");
        }

        if (trip.getStatus() != TripStatus.STARTED) {
            throw new InvalidTripStateException("Trip not in progress");
        }
        String authHeader = extractBearerToken();

        // Now call with token
        UserType userType = authClient.getUserType(userId, authHeader);


//        // Calculate fare
//        StopResponse endStop = routeClient.getNearestStop(
//                request.getLat(), request.getLon(), trip.getRouteId());

        FareCalculation fare = routeClient.calculateFare(
                trip.getRouteId(),
                trip.getStartStopId(),
                request.getEndStopId(),
//                endStop.getStopId(),
                userType
        );
        if (fare == null || fare.getFinalFare() == null) {
            throw new InvalidTripStateException("Fare calculation failed or returned null");
        }



        // Update trip
//        trip.setEndStopId(endStop.getStopId());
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
        TapMethod method;
        try {
            method = TapMethod.valueOf(request.getMethod());
        } catch (IllegalArgumentException e) {
            throw new InvalidTapException("Unknown tap method: " + request.getMethod());
        }


        // Record tap-out
        tapEventRepo.save(TapEvent.builder()
                .tripId(tripId)
                .type(TapType.OUT)
                .method(
                        method
                )
                        .deviceId(request.getDeviceId())

//                .stopId(endStop.getStopId())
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
    public void expireTrip(UUID tripId) throws ChangeSetPersister.NotFoundException, InvalidTapException {
        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(ChangeSetPersister.NotFoundException::new);

        if (!trip.getStatus().equals(TripStatus.STARTED)) {
            throw new IllegalStateException("Trip is not active");
        }

        Instant expiredEndTime = trip.getStartedAt().plusSeconds(maxTripDurationMinutes * 60);

        trip.setCompletedAt(expiredEndTime);
        trip.setStatus(TripStatus.EXPIRED);
        trip.setBaseFare(calculateMaxFare(trip));// your logic for max fare or penalty
        trip.setDiscountedFare(trip.getBaseFare()); // Assuming no discount for expired trips
        trip.setEndStopId(null); // No end stop for expired trips

        tripRepo.save(trip);

        // Charge wallet
        walletClient.deductFare(
                trip.getUserId(),
                trip.getBaseFare(),
                String.format("Trip %s expired", tripId)

        );
        TapMethod method;
        try {
            method = TapMethod.valueOf(String.valueOf(TapMethod.MANUAL));
        } catch (IllegalArgumentException e) {
            throw new InvalidTapException("Unknown tap method: " + TapMethod.MANUAL);
        }


        // Record tap-out
        tapEventRepo.save(TapEvent.builder()
                .tripId(tripId)
                .type(TapType.OUT)
                .method(
                        method
                )
                .deviceId(null) // No device for manual expiration
                .stopId(null)
                .recordedAt(Instant.now())
                .build());

        // Audit log
        auditLogRepo.save(TripAuditLog.builder()
                .tripId(tripId)
                .action(AuditAction.TRIP_COMPLETED)
                .performedBy(trip.getUserId())
                .newValue(String.format(
                        "{\"fare\":%.2f,\"discount\":%.2f}",
                        trip.getBaseFare(),
                        trip.getDiscountedFare()
                ))

                .build());

        eventPublisher.publishTripExpired(
                trip,
                new TripCompletedEvent(
                        trip.getId(),
                        trip.getUserId(),
                        trip.getDiscountedFare(),
                        expiredEndTime
                )
        );

//        auditService.logTripExpired(trip.getUserId(), tripId, expiredEndTime, trip.getFare());
    }

    private BigDecimal calculateMaxFare(Trip trip) {
        BigDecimal maxFare = BigDecimal.ZERO;
        // Implement your logic to calculate max fare or penalty fare
        List<RouteStopResponse> stops = Collections.singletonList(routeClient.getRouteStops(trip.getRouteId()));
        FareCalculation fare = routeClient.calculateFare(
                trip.getRouteId(),
                stops.getFirst().getStopId(),
                stops.getLast().getStopId(),
                UserType.REGULAR
        );
        if (fare == null) {
            maxFare = BigDecimal.valueOf(100); // Default penalty fare if calculation fails

        }else {

            maxFare = fare.getFinalFare().add(BigDecimal.valueOf(100));
        }
        return maxFare;

    }


    @Transactional
    public Page<TripResponse> getAllTrips(Pageable pageable) {
        return tripRepo.findAll(pageable).map(this::mapToResponse);

    }
    @Transactional
    public Page<TripResponse> getTripsByUserId(UUID userId, Pageable pageable) {
        if (userId == null) {
            throw new InvalidUserException("UserId is null");
        }

        // Get Authorization header from current HTTP request
        String authHeader = extractBearerToken();

        // Validate user with authHeader
        if (!authClient.validateUser(userId, authHeader)) {
            throw new InvalidUserException("User validation failed");
        }

        return tripRepo.findTripsByUserId(userId, pageable).map(this::mapToResponse);

    }


    @Transactional
    public TripResponse getActiveTrip(UUID userId) {
        Trip trip = tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED)
                .orElseThrow(() -> new TripNotFoundException("No active trip found for user"));

        return mapToResponse(trip);
    }

    @Transactional
    public List<TripResponse> getAllActiveTrips() {
        List<Trip> activeTrips = tripRepo.findAllByStatus(TripStatus.STARTED);
        if (activeTrips.isEmpty()) {
            return Collections.emptyList();
        }
        return activeTrips.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String extractBearerToken() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) throw new InvalidUserException("Cannot get request attributes");
        String header = attrs.getRequest().getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new InvalidUserException("Authorization header missing or invalid");
        }
        return header;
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


    public List<TripResponse> getTripsByVehicleId(UUID vehicleId) {

        if (vehicleId == null) {
            throw new ResourceNotFoundException("VehicleId is null");
        }

        List<Trip> trips = tripRepo.findByVehicleId(vehicleId);
        if (trips.isEmpty()) {
            return Collections.emptyList();
        }

        return trips.stream()
                .map(this::mapToResponse)
                .toList();
    }
}