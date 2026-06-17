package com.yugo.trip.controller;

import com.yugo.common.dto.trip.vehicle.VehicleTripResponse;
import com.yugo.trip.dto.request.EndVehicleTripRequest;
import com.yugo.trip.dto.request.StartVehicleTripRequest;
import com.yugo.trip.service.VehicleTripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-trips")
@RequiredArgsConstructor
@Tag(name = "Vehicle Trips", description = "Bus route start/end management. Requires OPERATOR or ADMIN role.")
public class VehicleTripController {
    private final VehicleTripService vehicleTripService;

    @PreAuthorize("hasRole('OPERATOR') or hasRole('ADMIN')")
    @PostMapping("/start")
    @Operation(
        summary = "Start a bus route trip",
        description = "Bus operator starts a vehicle trip on an assigned route. Must have an active operator assignment. Called when bus departs from terminus.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<VehicleTripResponse> startTrip(@RequestBody StartVehicleTripRequest request) {
        return ResponseEntity.ok(vehicleTripService.startTrip(request));
    }

    @PreAuthorize("hasRole('OPERATOR') or hasRole('ADMIN')")
    @PostMapping("/end")
    @Operation(
        summary = "End a bus route trip",
        description = "Bus operator ends the active vehicle trip when bus completes its route. Closes out all passenger trips still active on this bus.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<VehicleTripResponse> endTrip(
            @RequestBody EndVehicleTripRequest request
    ) {
        return ResponseEntity.ok(vehicleTripService.endTrip(
                request
        ));
    }

    @GetMapping("/{vehicleId}/active")
    @Operation(hidden = true)
    public ResponseEntity<?> getActiveTrip(@PathVariable UUID vehicleId) {
        VehicleTripResponse response = vehicleTripService.getActiveTrip(vehicleId);
        if (response == null || response.getTripId() == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }
    @GetMapping("/{vehicleId}/all")
    @Operation(hidden = true)
    public ResponseEntity<List<VehicleTripResponse>> getAllTripsByVehicleId(@PathVariable String vehicleId) {
        List<VehicleTripResponse> trips = vehicleTripService.getAllTripsByVehicleId(UUID.fromString(vehicleId));
        if (trips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(trips);
    }

    @GetMapping("/active")
    @Operation(hidden = true)
    public ResponseEntity<List<VehicleTripResponse>> getAllActiveTrips() {
        List<VehicleTripResponse> activeTrips = vehicleTripService.getAllActiveTrips();
        if (activeTrips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(activeTrips);
    }

    @GetMapping
    @Operation(hidden = true)
    public ResponseEntity<List<VehicleTripResponse>> getAllTrips() {
        List<VehicleTripResponse> allTrips = vehicleTripService.getAllTrips();
        if (allTrips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(allTrips);
    }
}
