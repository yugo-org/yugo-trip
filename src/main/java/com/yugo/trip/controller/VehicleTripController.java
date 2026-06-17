package com.yugo.trip.controller;

import com.yugo.common.dto.trip.vehicle.VehicleTripResponse;
import com.yugo.trip.dto.request.EndVehicleTripRequest;
import com.yugo.trip.dto.request.StartVehicleTripRequest;
import com.yugo.trip.service.VehicleTripService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-trips")
@RequiredArgsConstructor
public class VehicleTripController {
    private final VehicleTripService vehicleTripService;

    @PreAuthorize("hasRole('OPERATOR') or hasRole('ADMIN')")
    @PostMapping("/start")
    public ResponseEntity<VehicleTripResponse> startTrip(@RequestBody StartVehicleTripRequest request) {
        return ResponseEntity.ok(vehicleTripService.startTrip(request));
    }

    @PreAuthorize("hasRole('OPERATOR') or hasRole('ADMIN')")
    @PostMapping("/end")
    public ResponseEntity<VehicleTripResponse> endTrip(
            @RequestBody EndVehicleTripRequest request
    ) {
        return ResponseEntity.ok(vehicleTripService.endTrip(
                request
        ));
    }

    @GetMapping("/{vehicleId}/active")
    public ResponseEntity<?> getActiveTrip(@PathVariable UUID vehicleId) {
        VehicleTripResponse response = vehicleTripService.getActiveTrip(vehicleId);
        if (response == null || response.getTripId() == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }
    @GetMapping("/{vehicleId}/all")
    public ResponseEntity<List<VehicleTripResponse>> getAllTripsByVehicleId(@PathVariable String vehicleId) {
        List<VehicleTripResponse> trips = vehicleTripService.getAllTripsByVehicleId(UUID.fromString(vehicleId));
        if (trips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(trips);
    }

    @GetMapping("/active")
    public ResponseEntity<List<VehicleTripResponse>> getAllActiveTrips() {
        List<VehicleTripResponse> activeTrips = vehicleTripService.getAllActiveTrips();
        if (activeTrips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(activeTrips);
    }

    @GetMapping
    public ResponseEntity<List<VehicleTripResponse>> getAllTrips() {
        List<VehicleTripResponse> allTrips = vehicleTripService.getAllTrips();
        if (allTrips.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(allTrips);
    }
}
