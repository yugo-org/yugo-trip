package com.yugo.trip.service;

import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.dto.route.RouteStopResponse;
import com.yugo.common.dto.token.device.TapDeviceDTO;
import com.yugo.common.dto.trip.TripUserResponse;
import com.yugo.common.dto.wallet.WalletDTO;
import com.yugo.common.enums.TripStatus;
import com.yugo.common.enums.UserType;
import com.yugo.common.dto.token.TokenRequest;
import com.yugo.common.enums.vehicle.VehicleTripStatus;
import com.yugo.trip.client.AuthServiceClient;
import com.yugo.trip.client.TokenServiceClient;
import com.yugo.trip.client.WalletServiceClient;
import com.yugo.trip.dto.event.TripCompletedEvent;
import com.yugo.trip.dto.request.*;
import com.yugo.trip.dto.response.*;
import com.yugo.trip.dto.response.TripDetailResponse;
import com.yugo.trip.entity.*;
import com.yugo.trip.exception.*;
import com.yugo.trip.entity.enums.*;
import com.yugo.trip.repository.*;
import com.yugo.common.dto.route.FareCalculation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.crossstore.ChangeSetPersister;
import org.springframework.data.domain.Page;
import org.springframework.scheduling.annotation.Scheduled;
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
@Slf4j
public class TripService {
    private final TripRepository tripRepo;
    private final TapEventRepository tapEventRepo;
    private final AuthServiceClient authClient;
    private final WalletServiceClient walletClient;
    private final TripAuditLogRepository auditLogRepo;
    private final TripEventPublisher eventPublisher;
    private final RouteServiceClient routeClient;
    private final TokenServiceClient tokenClient;
    private final VehicleTripRepository vehicleTripRepo;
    private final VehicleRepository vehicleRepository;

    /** No rider pays more than this in a rolling 24h. */
    @org.springframework.beans.factory.annotation.Value("${yugo.fare.daily-cap-npr:150}")
    private java.math.BigDecimal dailyCapNpr;

    /** Changing bus inside this window is free. */
    @org.springframework.beans.factory.annotation.Value("${yugo.fare.transfer-window-minutes:30}")
    private long transferWindowMinutes;



    @Value("${trip.max-duration-minutes}")
    private long maxTripDurationMinutes;


    @Transactional
    public TripResponse startTrip(StartTripRequest request, UUID userId) throws InvalidTapException {
        return startTrip(request, userId, null);
    }

    /**
     * @param crewUserId the operator or conductor performing the tap, when there is one.
     *     The bus is taken from their active run in preference to the tap device's
     *     registration: the device row is configuration that drifts, while the run is the
     *     bus they are demonstrably driving right now. Getting this wrong does not fail
     *     the tap — it silently pays the fare to nobody.
     */
    public TripResponse startTrip(StartTripRequest request, UUID userId, UUID crewUserId)
            throws InvalidTapException {
        if (userId == null) {
            throw new InvalidUserException("UserId is null");
        }

        TapDeviceDTO tapDeviceDTO = tokenClient.getDeviceByDeviceId(request.getDeviceId());

        if (tapDeviceDTO == null || !tapDeviceDTO.isActive()) {
            throw new InvalidTapException("Invalid or inactive tap device");
        }


        // Get Authorization header from current HTTP request
        String authHeader = extractBearerToken();
        System.out.println("reached startTrip method with userId: " + userId);


        // Validate user with authHeader
        if (!authClient.validateUser(userId, authHeader)) {
            throw new InvalidUserException("User validation failed");
        }

        // Check for existing active trip
        if (tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED).isPresent()) {
            throw new InvalidTripStateException("User has an active trip");
        }

        // Validate wallet
//        WalletDTO walletDTO = walletClient.getWallet(userId);

        // Board stop: snap the bus's current GPS to the nearest stop ON THIS ROUTE.
        UUID startStopId = request.getStartStopId();
        if (startStopId == null) {
            startStopId = resolveNearestStopId(request.getRouteId(), request.getLat(), request.getLon());
        }

        Trip trip = Trip.builder()
                .userId(userId)
                .routeId(request.getRouteId())
                .vehicleId(resolveVehicleForTap(crewUserId, tapDeviceDTO.getVehicleId()))
                .startStopId(startStopId)
                .status(TripStatus.STARTED)
                .baseFare(BigDecimal.ZERO)
                // Set when boarding on a ticket — the fare is drawn from it at tap-out.
                .holdId(request.getHoldId())
                .build();


        trip = tripRepo.save(trip);

        TapMethod method;
        try {
            method = TapMethod.valueOf(request.getMethod());
        } catch (IllegalArgumentException e) {
            throw new InvalidTapException("Unknown tap method: " + request.getMethod());
        }
        if (method == TapMethod.NFC) {
            // tapDeviceDTO already fetched and validated above
            if (!tapDeviceDTO.isActive()) {
                throw new InvalidTapException("Inactive or invalid NFC tap device");
            }

            var validationResult = tokenClient.validateToken(
                    TokenRequest.builder()
                        .token(request.getToken())
                        .deviceId(tapDeviceDTO.getId())
                        .userId(userId.toString())
                        .build());

            if (!"Token Validated Successfully".equals(validationResult.getMessage())) {
                throw new InvalidTapException("Invalid or expired token");
            }
        }

        if (request.getDeviceId() == null || request.getDeviceId().isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
        }


        // Record tap-in
        TapEvent tapIn = TapEvent.builder()
                .tripId(trip.getId())
                .type(TapType.IN)
                .method(method)
                .deviceId(tapDeviceDTO.getId())
                .stopId(request.getStartStopId())
                .recordedAt(Instant.now())
                .metadata(Map.of(
                        "deviceModel", tapDeviceDTO.getDeviceName() != null ? tapDeviceDTO.getDeviceName() : "unknown",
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

        // Alight stop: snap the bus's current GPS to the nearest stop on the route.
        // With no usable fix, fall back to the route's LAST stop (the full ride) rather
        // than the first — never leave a trip unpriced.
        UUID endStopId = request.getEndStopId();
        if (endStopId == null) {
            endStopId = resolveAlightStopId(trip.getRouteId(), request.getLat(), request.getLon());
        }

        FareCalculation fare = routeClient.calculateFare(
                trip.getRouteId(),
                trip.getStartStopId(),
                endStopId,
                userType
        );
        if (fare == null || fare.getFinalFare() == null) {
            throw new InvalidTripStateException("Fare calculation failed or returned null");
        }
        // Free transfer, then daily cap: a rider is never charged more in a day than the
        // cap, and a quick change of bus doesn't cost twice.
        BigDecimal chargeable = applyTransferAndCap(userId, fare.getFinalFare());
        fare.setFinalFare(chargeable);



        TapMethod method;
        try {
            method = TapMethod.valueOf(request.getMethod());
        } catch (IllegalArgumentException e) {
            throw new InvalidTapException("Unknown tap method: " + request.getMethod());
        }

        // Update trip
        // Persist the stop the fare was actually computed from (GPS-resolved when the
        // tap carried no stop), not the null the client sent.
        trip.setEndStopId(endStopId);
        trip.setBaseFare(fare.getBaseFare());
        trip.setDiscountedFare(fare.getFinalFare());
        trip.setStatus(TripStatus.COMPLETED);
        trip.setCompletedAt(Instant.now());
        tripRepo.save(trip);

        // Record tap-out (before wallet charge — if this fails, transaction rolls back and wallet is never charged)
        tapEventRepo.save(TapEvent.builder()
                .tripId(tripId)
                .type(TapType.OUT)
                .method(method)
                .deviceId(request.getDeviceId())
                .stopId(endStopId)
                .recordedAt(Instant.now())
                .build());

        Vehicle vehicle = trip.getVehicleId() != null
                ? vehicleRepository.findById(trip.getVehicleId()).orElse(null) : null;
        UUID orgId = vehicle != null ? vehicle.getOrgId() : null;
        UUID ownerUserId = vehicle != null ? vehicle.getOwnerUserId() : null;

        if (fare.getFinalFare().compareTo(BigDecimal.ZERO) <= 0) {
            // Free transfer or daily cap reached — nothing to charge, so no wallet
            // movement and no ledger entry.
            log.info("Trip {} is free (transfer or daily cap)", tripId);
        } else if (trip.getHoldId() != null) {
            // Boarded on a ticket: draw the fare from the ticket's locked value. The
            // wallet is untouched — that money was already reserved when the ticket
            // was bought. Settle also writes the operator/platform ledger split.
            HoldSettleResponse settled = walletClient.settleHold(HoldSettleRequest.builder()
                    .holdId(trip.getHoldId())
                    .userId(userId)
                    .fareNpr(fare.getFinalFare())
                    .clientTripUuid(tripId)
                    .orgId(orgId)
                    .ownerUserId(ownerUserId)
                    .build());
            if (settled != null && settled.isOwed()) {
                trip.setOwedAmount(settled.getOwedAmount());
                log.info("Ticket {} short by {} NPR on trip {}", trip.getHoldId(),
                        settled.getOwedAmount(), tripId);
            }
        } else {
            // Pay-as-you-go: charge the wallet, then record the split.
            walletClient.deductFare(
                    userId,
                    fare.getFinalFare(),
                    String.format("Trip %s completed", tripId),
                    tripId);
            // Best-effort: the passenger is already charged; a ledger hiccup must not fail the tap-out.
            try {
                if (orgId == null && ownerUserId == null) {
                    // The 95% share has nowhere to go: the vehicle has no operator and no
                    // owner. The passenger is still charged, so this is money the platform
                    // keeps by accident — worth an error in the log, not silence.
                    log.error("Fare {} NPR on trip {} has no operator to credit — vehicle {} "
                            + "has neither an organisation nor an owner",
                            fare.getFinalFare(), tripId, trip.getVehicleId());
                }
                walletClient.recordFare(userId, orgId, ownerUserId, fare.getFinalFare(), tripId);
            } catch (Exception e) {
                log.warn("Fare split ledger failed for trip {}: {}", tripId, e.getMessage());
            }
        }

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
        trip.setBaseFare(calculateExpiredFare(trip));
        trip.setDiscountedFare(trip.getBaseFare());
        trip.setEndStopId(null);

        tripRepo.save(trip);

        // Charge wallet
        walletClient.deductFare(
                trip.getUserId(),
                trip.getBaseFare(),
                String.format("Trip %s expired", tripId),
                tripId);
        // Record tap-out (system-generated on expiry)
        tapEventRepo.save(TapEvent.builder()
                .tripId(tripId)
                .type(TapType.OUT)
                .method(TapMethod.MANUAL)
                .deviceId(null)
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

    private BigDecimal calculateExpiredFare(Trip trip) {
        try {
            com.yugo.common.dto.route.RouteResponse route = routeClient.getRouteById(trip.getRouteId());
            if (route == null) return BigDecimal.valueOf(50);

            if ("FLAT".equalsIgnoreCase(route.getFareMode()) && route.getFlatFare() != null) {
                return route.getFlatFare();
            }

            List<RouteStopResponse> stops = routeClient.getRouteStops(trip.getRouteId());
            if (stops == null || stops.size() < 2) return BigDecimal.valueOf(50);

            UUID fromStop = trip.getStartStopId() != null ? trip.getStartStopId() : stops.get(0).getStopId();
            UUID medianStop = stops.get(stops.size() / 2).getStopId();

            FareCalculation fare = routeClient.calculateFare(trip.getRouteId(), fromStop, medianStop, UserType.REGULAR);
            if (fare == null || fare.getFinalFare() == null) return BigDecimal.valueOf(50);
            return fare.getFinalFare();
        } catch (Exception e) {
            return BigDecimal.valueOf(50);
        }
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
        return tripRepo.findTripsByUserId(userId, pageable).map(this::mapToResponse);
    }

    /**
     * The rides a travel ticket paid for. A passenger sees where their locked money went;
     * an administrator answering "what happened to my ticket" sees the same list.
     */
    @Transactional
    public Page<TripResponse> getTripsByHoldId(UUID holdId, UUID currentUserId, String userRole,
                                               Pageable pageable) {
        boolean isStaff = userRole != null
                && (userRole.contains("ADMIN") || userRole.contains("ORG_OWNER")
                    || userRole.contains("ORG_MANAGER"));
        Page<Trip> trips = tripRepo.findByHoldIdOrderByStartedAtDesc(holdId, pageable);
        // A ticket's history is the passenger's own business; staff may see it for support.
        if (!isStaff) {
            boolean someoneElses = trips.getContent().stream()
                    .anyMatch(t -> !t.getUserId().equals(currentUserId));
            if (someoneElses) {
                throw new InvalidUserException("That ticket belongs to another passenger");
            }
        }
        return trips.map(this::mapToResponse);
    }

    @Transactional
    public Page<TripResponse> getTripsFiltered(UUID currentUserId, String userRole,
                                               UUID filterUserId, UUID vehicleId,
                                               TripStatus status, Pageable pageable) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);
        UUID scopedUserId = isAdmin ? filterUserId : currentUserId;
        return tripRepo.findFiltered(scopedUserId, vehicleId, status, pageable)
                       .map(this::mapToResponse);
    }

    @Transactional
    public TripDetailResponse getTripById(UUID tripId, UUID currentUserId, String userRole) {
        Trip trip = tripRepo.findById(tripId)
                .orElseThrow(() -> new TripNotFoundException("Trip not found"));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);
        boolean isOwner = trip.getUserId().equals(currentUserId);
        // An operator may view trips that happened on a vehicle they ran.
        boolean isOperatorOfVehicle = "OPERATOR".equalsIgnoreCase(userRole)
                && trip.getVehicleId() != null
                && vehicleTripRepo.existsByVehicleIdAndOperatorId(trip.getVehicleId(), currentUserId);
        if (!isAdmin && !isOwner && !isOperatorOfVehicle) {
            throw new InvalidUserException("Access denied");
        }

        TripDetailResponse detail = TripDetailResponse.builder()
                .tripId(trip.getId())
                .userId(trip.getUserId())
                .status(trip.getStatus().name())
                .routeId(trip.getRouteId())
                .vehicleId(trip.getVehicleId())
                .baseFare(trip.getBaseFare())
                .discountedFare(trip.getDiscountedFare())
                .currency(trip.getCurrency() != null ? trip.getCurrency() : "NPR")
                .startedAt(trip.getStartedAt())
                .completedAt(trip.getCompletedAt())
                .build();

        try {
            com.yugo.common.dto.route.RouteResponse route = routeClient.getRouteById(trip.getRouteId());
            if (route != null) {
                detail.setRouteCode(route.getCode());
                detail.setRouteName(route.getName());
                detail.setFareMode(route.getFareMode());
            }
        } catch (Exception ignored) {}

        try {
            List<RouteStopResponse> stops = routeClient.getRouteStops(trip.getRouteId());
            if (stops != null) {
                stops.stream()
                     .filter(s -> s.getStopId().equals(trip.getStartStopId()))
                     .findFirst()
                     .ifPresent(s -> detail.setStartStop(TripDetailResponse.StopDetail.builder()
                             .id(s.getStopId()).name(s.getStopName())
                             .latitude(s.getLatitude()).longitude(s.getLongitude())
                             .build()));
                if (trip.getEndStopId() != null) {
                    stops.stream()
                         .filter(s -> s.getStopId().equals(trip.getEndStopId()))
                         .findFirst()
                         .ifPresent(s -> detail.setEndStop(TripDetailResponse.StopDetail.builder()
                                 .id(s.getStopId()).name(s.getStopName())
                                 .latitude(s.getLatitude()).longitude(s.getLongitude())
                                 .build()));
                }
            }
        } catch (Exception ignored) {}

        return detail;
    }


    @Transactional
    public TripResponse getActiveTrip(UUID userId) {
        Trip trip = tripRepo.findByUserIdAndStatus(userId, TripStatus.STARTED)
                .orElseThrow(() -> new TripNotFoundException("No active trip found for user"));

        return mapToResponse(trip);
    }

    /**
     * Free-transfer window and daily cap, in that order.
     *
     * A rider changing buses inside the transfer window is not charged again, and no
     * rider pays more than the daily cap however many trips they take. Both are the
     * standard protections riders expect from a transit fare system.
     */
    private BigDecimal applyTransferAndCap(UUID userId, BigDecimal fare) {
        Instant dayStart = Instant.now().minus(java.time.Duration.ofHours(24));
        List<Trip> today = tripRepo.findAllByUserIdAndStatusAndCompletedAtAfter(
                userId, TripStatus.COMPLETED, dayStart);

        // ONE free transfer per paid journey: find the last trip the rider actually paid
        // for; if it is inside the window and they have not already used their transfer,
        // this leg is free. Otherwise a single fare would buy unlimited rides.
        Instant transferCutoff = Instant.now().minus(java.time.Duration.ofMinutes(transferWindowMinutes));
        Trip lastPaid = today.stream()
                .filter(t -> t.getCompletedAt() != null
                        && t.getDiscountedFare() != null
                        && t.getDiscountedFare().compareTo(BigDecimal.ZERO) > 0)
                .max(java.util.Comparator.comparing(Trip::getCompletedAt))
                .orElse(null);
        if (lastPaid != null && lastPaid.getCompletedAt().isAfter(transferCutoff)) {
            boolean transferAlreadyUsed = today.stream().anyMatch(t ->
                    t.getCompletedAt() != null
                            && t.getCompletedAt().isAfter(lastPaid.getCompletedAt())
                            && (t.getDiscountedFare() == null
                                || t.getDiscountedFare().compareTo(BigDecimal.ZERO) == 0));
            if (!transferAlreadyUsed) {
                log.info("Free transfer for user {} — one per paid journey, within {} min",
                        userId, transferWindowMinutes);
                return BigDecimal.ZERO;
            }
        }

        // Daily cap: charge only up to what is left of the cap.
        BigDecimal paidToday = today.stream()
                .map(t -> t.getDiscountedFare() != null ? t.getDiscountedFare() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal capLeft = dailyCapNpr.subtract(paidToday);
        if (capLeft.compareTo(BigDecimal.ZERO) <= 0) {
            log.info("Daily cap reached for user {} ({} NPR) — trip is free", userId, dailyCapNpr);
            return BigDecimal.ZERO;
        }
        return fare.min(capLeft);
    }

    /**
     * Verify a scanned string as a ticket. Returns null when it isn't one (a normal
     * short-lived QR), so the caller can fall back to the online path.
     */
    public com.yugo.trip.dto.response.TicketClaims verifyTicket(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            return tokenClient.verifyTicket(java.util.Map.of("token", token));
        } catch (Exception e) {
            log.debug("Not a ticket token ({}), using the online QR path", e.getMessage());
            return null;
        }
    }

    /**
     * The bus a tap happened on: the crew's active run when there is one, otherwise the
     * vehicle the tap device is registered to.
     */
    private UUID resolveVehicleForTap(UUID crewUserId, UUID deviceVehicleId) {
        if (crewUserId != null) {
            var runs = vehicleTripRepo.findActiveForUser(crewUserId, VehicleTripStatus.IN_PROGRESS);
            if (!runs.isEmpty() && runs.get(0).getVehicleId() != null) {
                return runs.get(0).getVehicleId();
            }
        }
        return deviceVehicleId;
    }

    /**
     * Validate a scanned one-shot QR code and return the passenger it was issued to.
     *
     * This is what makes the scan mean anything: the token service checks the signature,
     * the expiry and the replay nonce, so a made-up string, a screenshot of an old code,
     * or a second scan of the same code all fail here rather than silently opening a trip
     * against whatever passenger id the caller supplied.
     */
    public UUID validateQrToken(String token) throws InvalidTapException {
        if (token == null || token.isBlank()) {
            throw new InvalidTapException("No code was scanned.");
        }
        try {
            Object uid = tokenClient.validateQr(java.util.Map.of("token", token)).get("userId");
            if (uid == null) throw new InvalidTapException("That code is not valid.");
            return UUID.fromString(uid.toString());
        } catch (InvalidTapException e) {
            throw e;
        } catch (Exception e) {
            log.warn("QR validation rejected a scan: {}", e.getMessage());
            throw new InvalidTapException("That code is not valid, has expired, or was already used.");
        }
    }

    /**
     * Nearest stop to a GPS point, restricted to stops ON THE GIVEN ROUTE (never a
     * stop from another route). Falls back to the route's first stop when no usable
     * coordinate is supplied.
     */
    /**
     * Alight stop from GPS; with no usable fix, the route's LAST stop so the passenger
     * is charged the full ride instead of a zero-distance (free) trip.
     */
    private UUID resolveAlightStopId(UUID routeId, Double lat, Double lon) throws InvalidTapException {
        boolean hasFix = lat != null && lon != null && !(lat == 0.0 && lon == 0.0);
        if (hasFix) {
            return resolveNearestStopId(routeId, lat, lon);
        }
        List<RouteStopResponse> stops = routeClient.getRouteStops(routeId);
        if (stops == null || stops.isEmpty()) {
            throw new InvalidTapException("Route has no stops configured: " + routeId);
        }
        return stops.get(stops.size() - 1).getStopId();
    }

    private UUID resolveNearestStopId(UUID routeId, Double lat, Double lon) throws InvalidTapException {
        List<RouteStopResponse> stops = routeClient.getRouteStops(routeId);
        if (stops == null || stops.isEmpty()) {
            throw new InvalidTapException("Route has no stops configured: " + routeId);
        }
        boolean hasFix = lat != null && lon != null && !(lat == 0.0 && lon == 0.0);
        if (!hasFix) {
            return stops.get(0).getStopId();
        }
        RouteStopResponse nearest = null;
        double best = Double.MAX_VALUE;
        for (RouteStopResponse s : stops) {
            if (s.getLatitude() == null || s.getLongitude() == null) continue;
            double d = haversineMeters(lat, lon, s.getLatitude(), s.getLongitude());
            if (d < best) {
                best = d;
                nearest = s;
            }
        }
        return (nearest != null ? nearest : stops.get(0)).getStopId();
    }

    private static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * (2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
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

    public List<TripUserResponse> getAllActiveTripUsersByVehicleId(String id) {

        if (id == null) {
            throw new ResourceNotFoundException("Id is null");
        }
        UUID uuid = UUID.fromString(id);

        // On-board passengers = STARTED trips on this vehicle. Do NOT require a tap
        // device — the list is valid whether or not a reader is registered.
        List<Trip> activeTrips = tripRepo.findAllByVehicleIdAndStatus(uuid, TripStatus.STARTED);

        if (activeTrips.isEmpty()) {
            return Collections.emptyList();
        }

        List<UUID> userIds = activeTrips.stream()
                .map(Trip::getUserId)
                .toList();

        List<UserResponse> users = authClient.getUserDetails(userIds);

        // Map userId to UserResponse for quick lookup
        Map<UUID, UserResponse> userMap = users.stream()
                .collect(java.util.stream.Collectors.toMap(UserResponse::getId, u -> u));

        // Map each trip to TripUserResponse
        return activeTrips.stream()
                .map(trip -> {
                    UserResponse user = userMap.get(trip.getUserId());
                    return TripUserResponse.builder()
                            .tripId(trip.getId().toString())
                            .user(user)
                            .fare(trip.getDiscountedFare() != null ? trip.getDiscountedFare().toString() : null)
                            .status(trip.getStatus())
                            .startTime(trip.getStartedAt())
                            .endTime(trip.getCompletedAt())
                            .startStopName(null) // You can fetch stop name if needed
                            .endStopName(null)   // You can fetch stop name if needed
                            .build();
                })
                .toList();
    }

    public List<TripUserResponse> getAllTripUsersByVehicleId(String id) {
        if (id == null) {
            throw new ResourceNotFoundException("Vehicle ID is null");
        }

        UUID deviceIdUUID = UUID.fromString(id);

        TapDeviceDTO device = tokenClient.getDevicesByVehicleId(deviceIdUUID);
        if (device == null || !device.isActive()) {
            throw new ResourceNotFoundException("Device not found or inactive");
        }

        List<Trip> trips = tripRepo.findByVehicleId(device.getVehicleId());
        if (trips.isEmpty()) {
            return Collections.emptyList();
        }

        // Extract userIds from trips
        List<UUID> userIds = trips.stream()
                .map(Trip::getUserId)
                .toList();

        // Fetch user details for all userIds
        List<UserResponse> users = authClient.getUserDetails(
                userIds
        );

        // Map userId to UserResponse for quick lookup
        Map<UUID, UserResponse> userMap = users.stream()
                .collect(java.util.stream.Collectors.toMap(UserResponse::getId, u -> u));

        // Map each trip to TripUserResponse
        return trips.stream()
                .map(trip -> {
                    UserResponse user = userMap.get(trip.getUserId());
                    return TripUserResponse.builder()
                            .tripId(trip.getId().toString())
                            .user(user)
                            .fare(trip.getDiscountedFare() != null ? trip.getDiscountedFare().toString() : null)
                            .status(trip.getStatus())
                            .startTime(trip.getStartedAt())
                            .endTime(trip.getCompletedAt())
                            .startStopName(null) // You can fetch stop name if needed
                            .endStopName(null)   // You can fetch stop name if needed
                            .build();
                })
                .toList();
    }
}