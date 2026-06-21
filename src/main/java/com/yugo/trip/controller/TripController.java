package com.yugo.trip.controller;


import com.yugo.common.dto.trip.TripUserResponse;
import com.yugo.trip.config.security.CurrentUser;
import com.yugo.trip.dto.request.EndTripRequest;
import com.yugo.trip.dto.request.StartTripRequest;
import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.exception.InvalidTapException;
import com.yugo.trip.exception.TripNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.yugo.trip.service.TripService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trips")
@Tag(name = "Trips", description = "Passenger tap-in/tap-out and trip history. Requires authentication (PASSENGER role).")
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
                                  @RequestHeader("X-User-Id") UUID userId) throws InvalidTapException {
        try {
            if(tripService.getActiveTrip(userId) != null) {
                throw new InvalidTapException("User already has an active trip. Please tap out first");
            }
        } catch (TripNotFoundException e) {
            // No active trip found, allow starting a new trip
        }
        return tripService.startTrip(request, userId);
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
            @RequestHeader("X-User-Id") UUID userId) throws InvalidTapException {
        try {
            tripService.getActiveTrip(userId);
        } catch (TripNotFoundException e) {
            throw new InvalidTapException("No active trip found. Please start a trip first.");
        }
        return tripService.endTrip(tripId, endTripRequest, userId);
    }


    @GetMapping("/{vehicleId}")
    @Operation(hidden = true)
    public List<TripResponse> getTripsByVehicleId(@PathVariable UUID vehicleId){
        return tripService.getTripsByVehicleId(vehicleId);
    }

    @GetMapping("/active")
    @Operation(
        summary = "Get current active trip",
        description = "Returns the passenger's currently active trip, if any. Use to check tap-in status.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public TripResponse getActiveTrip(@RequestHeader("X-User-Id") UUID userId) {
        return tripService.getActiveTrip(userId);
    }

    @GetMapping
    @Operation(summary = "List all trips", description = "Returns paginated trip history across all passengers. ADMIN only.", security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    public Page<TripResponse> getAllTrips(Pageable pageable) {
        return tripService.getAllTrips(pageable);
    }

    @GetMapping("/active/all")
    @Operation(summary = "List all active trips", description = "Returns currently active trips across all passengers. ADMIN only.", security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasRole('ADMIN')")
    public List<TripResponse> getAllActiveTrips() {
        return tripService.getAllActiveTrips();
    }

    @GetMapping("/user")
    @Operation(
        summary = "Get trip history",
        description = "Returns paginated trip history for the authenticated passenger. Sorted by most recent first.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public Page<TripResponse> getTripsByUserId(@RequestHeader("X-User-Id") UUID userId, Pageable pageable) {
        return tripService.getTripsByUserId(userId, pageable);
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
