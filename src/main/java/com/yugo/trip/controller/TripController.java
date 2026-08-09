package com.yugo.trip.controller;

import com.yugo.common.dto.trip.TripUserResponse;
import com.yugo.common.enums.TripStatus;
import com.yugo.trip.dto.request.EndTripRequest;
import com.yugo.trip.dto.request.StartTripRequest;
import com.yugo.trip.dto.response.TripDetailResponse;
import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.exception.InvalidTapException;
import com.yugo.trip.exception.TripNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.yugo.trip.service.TripService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@Tag(name = "Trips", description = "Passenger tap-in/tap-out and trip history.")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    @PostMapping("/start")
    @Operation(
        summary = "Tap in — start a trip",
        description = "Passenger taps NFC card at bus stop to begin a trip. Requires active wallet with sufficient balance. Only one active trip allowed at a time.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse startTrip(@Valid @RequestBody StartTripRequest request,
                                  @RequestHeader("X-User-Id") UUID userId,
                                  @RequestHeader(value = "X-User-Role", required = false) String userRole)
            throws InvalidTapException {
        UUID passengerId = resolvePassenger(request.getPassengerUserId(), userId, userRole);
        try {
            if (tripService.getActiveTrip(passengerId) != null) {
                throw new InvalidTapException("User already has an active trip. Please tap out first");
            }
        } catch (TripNotFoundException e) {
            // No active trip found, allow starting a new trip
        }
        return tripService.startTrip(request, passengerId);
    }

    /**
     * The result of a tap, keyed on the scanned code.
     *
     * A camera fires many frames a second and a flaky connection invites retries, so the
     * same code reaches this endpoint more than once. The code is single use, so the second
     * attempt would be rejected as a replay and the crew would be told the passenger's
     * fresh code was "already used" — for a tap that in fact succeeded.
     *
     * Returning the first result for a repeated code makes the tap idempotent: one scan is
     * one trip, however many times the request arrives. Replay protection is unaffected —
     * a repeat cannot open a second trip or charge a second fare, which is what it is for.
     */
    private final java.util.Map<String, TapMemo> recentTaps = new java.util.concurrent.ConcurrentHashMap<>();

    private record TapMemo(com.yugo.trip.dto.response.TapResponse response, java.time.Instant at) {}

    /** Codes live five minutes, so a memo outliving that can never be asked for again. */
    private void forgetOldTaps() {
        java.time.Instant cutoff = java.time.Instant.now().minusSeconds(360);
        recentTaps.entrySet().removeIf(e -> e.getValue().at().isBefore(cutoff));
    }

    @PostMapping("/tap")
    @Operation(
        summary = "Tap — backend decides entry or exit",
        description = "One tap: if the passenger has an active trip it's ended (fare settled), otherwise a new trip starts. The operator/passenger never picks a direction.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public com.yugo.trip.dto.response.TapResponse tap(
            @Valid @RequestBody StartTripRequest request,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) throws InvalidTapException {
        requireOperatorTap(userRole);

        forgetOldTaps();
        TapMemo seen = recentTaps.get(request.getToken());
        if (seen != null) {
            return seen.response();
        }

        // A scanned ticket identifies its own owner: verify the signature and take the
        // passenger + ticket from the token, so an offline passenger needs no live QR.
        UUID ticketHoldId = null;
        UUID passengerId;
        com.yugo.trip.dto.response.TicketClaims ticket = tripService.verifyTicket(request.getToken());
        if (ticket != null) {
            passengerId = ticket.getUserId();
            ticketHoldId = ticket.getHoldId();
        } else {
            // Not a ticket, so it must be a live QR code — and it has to actually verify.
            // The passenger comes from the signed token, never from the request body: the
            // body is written by the crew's device, so trusting it would let a tap charge
            // any passenger without that passenger ever being present.
            passengerId = tripService.validateQrToken(request.getToken());
            UUID claimed = request.getPassengerUserId();
            if (claimed != null && !claimed.equals(passengerId)) {
                throw new InvalidTapException("That code belongs to a different passenger.");
            }
        }

        TripResponse active = null;
        try {
            active = tripService.getActiveTrip(passengerId);
        } catch (TripNotFoundException ignored) {
            // No active trip — this tap is an entry.
        }

        if (active != null) {
            EndTripRequest end = new EndTripRequest();
            end.setPassengerUserId(passengerId);
            end.setMethod(request.getMethod());
            end.setLat(request.getLat());
            end.setLon(request.getLon());
            end.setEndStopId(request.getStartStopId());
            // Carry the tap device through for the audit trail (operator app session id).
            if (request.getDeviceId() != null) {
                try {
                    end.setDeviceId(UUID.fromString(request.getDeviceId()));
                } catch (IllegalArgumentException ignored) {
                    // Non-UUID device labels (e.g. "TAP-BUS-001") aren't stored on the end request.
                }
            }
            return remember(request.getToken(), new com.yugo.trip.dto.response.TapResponse("OUT",
                    tripService.endTrip(active.getTripId(), end, passengerId)));
        }
        // Boarding on a ticket: remember it so the fare is drawn from the ticket, not the wallet.
        request.setHoldId(ticketHoldId);
        // `userId` is the crew member scanning. Their run knows which bus this is, which
        // is what decides who gets paid for the ride.
        return remember(request.getToken(), new com.yugo.trip.dto.response.TapResponse("IN",
                tripService.startTrip(request, passengerId, userId)));
    }

    /** Keep a tap's outcome so a repeat of the same code replays it instead of failing. */
    private com.yugo.trip.dto.response.TapResponse remember(
            String token, com.yugo.trip.dto.response.TapResponse response) {
        if (token != null && !token.isBlank()) {
            recentTaps.put(token, new TapMemo(response, java.time.Instant.now()));
        }
        return response;
    }

    @PostMapping("/{tripId}/end")
    @Operation(
        summary = "Tap out — end a trip",
        description = "Passenger taps out at destination stop. Calculates fare based on distance and deducts from wallet. Trip must be active.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public TripResponse endTrip(
            @PathVariable UUID tripId,
            @Valid @RequestBody EndTripRequest endTripRequest,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) throws InvalidTapException {
        requireOperatorTap(userRole);
        UUID passengerId = resolvePassenger(endTripRequest.getPassengerUserId(), userId, userRole);
        try {
            tripService.getActiveTrip(passengerId);
        } catch (TripNotFoundException e) {
            throw new InvalidTapException("No active trip found. Please start a trip first.");
        }
        return tripService.endTrip(tripId, endTripRequest, passengerId);
    }

    /**
     * Whose trip is this? A conductor/operator (or admin) tapping on a passenger's behalf sends
     * the passenger id in the body — it survives the gateway, whereas X-User-Id is overwritten
     * with the caller's own id. For passenger self-service, fall back to X-User-Id.
     */
    private UUID resolvePassenger(UUID bodyPassengerId, UUID callerId, String role) {
        boolean actsForOther = role != null
                && (role.contains("OPERATOR") || role.contains("CONDUCTOR") || role.contains("ADMIN"));
        return (actsForOther && bodyPassengerId != null) ? bodyPassengerId : callerId;
    }

    /**
     * A tap must be performed by the crew — their app session is the tap device (there is
     * no separate reader hardware). A passenger cannot end their own trip from their phone
     * and skip the stop/fare; they show their QR and the conductor scans it.
     */
    private void requireOperatorTap(String role) throws InvalidTapException {
        boolean isCrew = role != null
                && (role.contains("OPERATOR") || role.contains("CONDUCTOR") || role.contains("ADMIN"));
        if (!isCrew) {
            throw new InvalidTapException("Show your QR to the conductor to tap out.");
        }
    }

    @GetMapping
    @Operation(
        summary = "List trips",
        description = "ADMIN: paginated list of all trips, filterable by userId, vehicleId, status. PASSENGER: own trips only (userId/vehicleId filters ignored).",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public Page<TripResponse> getTrips(
            @RequestHeader("X-User-Id") UUID currentUserId,
            @RequestHeader("X-User-Role") String userRole,
            @Parameter(description = "Filter by user (ADMIN only)") @RequestParam(required = false) UUID userId,
            @Parameter(description = "Filter by vehicle (ADMIN only)") @RequestParam(required = false) UUID vehicleId,
            @Parameter(description = "Filter by status (e.g. STARTED, COMPLETED)") @RequestParam(required = false) TripStatus status,
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return tripService.getTripsFiltered(currentUserId, userRole, userId, vehicleId, status, pageable);
    }

    @GetMapping("/{tripId}")
    @Operation(
        summary = "Get trip detail",
        description = "Returns full trip detail including route info and stop names/coordinates. ADMIN sees any trip; an OPERATOR sees trips on vehicles they ran; PASSENGER sees own trips only.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public TripDetailResponse getTripById(
            @PathVariable UUID tripId,
            @RequestHeader("X-User-Id") UUID currentUserId,
            @RequestHeader("X-User-Role") String userRole) {
        return tripService.getTripById(tripId, currentUserId, userRole);
    }

    @GetMapping("/by-ticket/{holdId}")
    @Operation(
        summary = "Rides paid for by a travel ticket",
        description = "Where a ticket's locked value went, newest first.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public Page<TripResponse> getTripsByTicket(
            @PathVariable UUID holdId,
            @RequestHeader("X-User-Id") UUID currentUserId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return tripService.getTripsByHoldId(holdId, currentUserId, userRole,
                org.springframework.data.domain.PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/users/{vehicleId}/active")
    @Operation(hidden = true)
    public List<TripUserResponse> getActiveTripsByVehicleId(@PathVariable String vehicleId) {
        return tripService.getAllActiveTripUsersByVehicleId(vehicleId);
    }

    @GetMapping("/users/{vehicleId}")
    @Operation(hidden = true)
    public List<TripUserResponse> getAllTripsByVehicleId(@PathVariable String vehicleId) {
        return tripService.getAllTripUsersByVehicleId(vehicleId);
    }
}
