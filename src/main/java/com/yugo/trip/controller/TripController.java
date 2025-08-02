package com.yugo.trip.controller;


import com.yugo.common.dto.trip.TripUserResponse;
import com.yugo.trip.config.security.CurrentUser;
import com.yugo.trip.dto.request.EndTripRequest;
import com.yugo.trip.dto.request.StartTripRequest;
import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.exception.InvalidTapException;
import com.yugo.trip.exception.TripNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/trips")
@Tag(name = "Trip Management")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    @PostMapping("/start")
    @Operation(summary = "Start a new trip")
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse startTrip(@Valid @RequestBody StartTripRequest request,
                                  @RequestParam UUID userId) throws InvalidTapException {
        try {
            if(tripService.getActiveTrip(userId) != null) {
                throw new InvalidTapException("User already has an active trip. Please tap out first");
            }
        } catch (TripNotFoundException e) {
            // No active trip found, allow starting a new trip
        }
        System.out.println("Starting trip for user: " + userId);
        return tripService.startTrip(request, userId);
    }


    @PostMapping("/{tripId}/end")
    @Operation(summary = "End an ongoing trip")
    public TripResponse endTrip(
            @PathVariable UUID tripId,
            @Valid @RequestBody EndTripRequest endTripRequest,
            @RequestHeader("X-User-ID") UUID userId) throws InvalidTapException {
        if (getActiveTrip(userId) == null) {
            throw new InvalidTapException("No active trip found for the user. Please start a trip first.");
        }

        return tripService.endTrip(tripId, endTripRequest, userId);
    }


    @GetMapping("/{vehicleId}")
    @Operation(summary = "Get all trips for a specific vehicle")
    public List<TripResponse> getTripsByVehicleId(@PathVariable UUID vehicleId){
        return tripService.getTripsByVehicleId(vehicleId);
    }

    @GetMapping("/active")
    @Operation(summary = "Get active trip for the user")
    public TripResponse getActiveTrip(@RequestParam UUID userId) {
        return tripService.getActiveTrip(userId);
    }

    @GetMapping
    @Operation(
            summary = "Get all trips for all of the users",
            description = "Retrieves all trips associated with the current user."
    )
    @PreAuthorize("hasRole('ADMIN')")
    public Page<TripResponse> getAllTrips(Pageable pageable) {
        return tripService.getAllTrips(pageable);
    }

    @GetMapping("/active/all")
    @Operation(
            summary = "Get all active trips",
            description = "Retrieves all active trips across all users."
    )
    @PreAuthorize("hasRole('ADMIN')")
    public List<TripResponse> getAllActiveTrips() {
        return tripService.getAllActiveTrips();
    }

    @GetMapping("/user")
    @Operation(
            summary = "Get trips by user ID",
            description = "Retrieves all trips associated with a specific user ID."
    )
    public Page<TripResponse> getTripsByUserId(@RequestParam UUID userId, Pageable pageable) {
        return tripService.getTripsByUserId(userId, pageable);
    }


    @GetMapping("/users/{vehicleId}/active")
    @Operation(
            summary = "Get all passengers' active trips for a specific vehicle",
            description = "Retrieves all active trips for passengers associated with a specific vehicle by its ID"
    )
    public List<TripUserResponse> getActiveTripsByVehicleId(@PathVariable String vehicleId) {
        return tripService.getAllActiveTripUsersByVehicleId(vehicleId);
    }

    @GetMapping("/users/{vehicleId}")
    @Operation(
            summary = "Get all passengers' trips for a specific vehicle",
            description = "Retrieves all trips for passengers associated with a specific vehicle by its ID"
    )
    public List<TripUserResponse> getAllTripsByVehicleId(@PathVariable String vehicleId) {
        return tripService.getAllTripUsersByVehicleId(vehicleId);
    }




}
