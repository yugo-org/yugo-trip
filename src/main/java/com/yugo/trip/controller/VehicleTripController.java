package com.yugo.trip.controller;

import com.yugo.common.dto.trip.vehicle.VehicleTripResponse;
import com.yugo.common.enums.vehicle.VehicleTripStatus;
import com.yugo.trip.dto.request.EndVehicleTripRequest;
import com.yugo.trip.dto.request.StartVehicleTripRequest;
import com.yugo.trip.repository.VehicleTripRepository;
import com.yugo.trip.service.VehicleTripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-trips")
@RequiredArgsConstructor
@Tag(name = "Vehicle Trips", description = "Bus route start/end and trip history.")
public class VehicleTripController {

    private final VehicleTripService vehicleTripService;
    private final VehicleTripRepository vehicleTripRepository;

    @PreAuthorize("hasAnyRole('OPERATOR','DRIVER','ADMIN','ORG_OWNER')")
    @PostMapping("/start")
    @Operation(summary = "Start a vehicle trip",
               description = "Operator starts a bus trip on an assigned route.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<VehicleTripResponse> startTrip(@RequestBody StartVehicleTripRequest request) {
        return ResponseEntity.ok(vehicleTripService.startTrip(request));
    }

    @PreAuthorize("hasAnyRole('OPERATOR','DRIVER','ADMIN','ORG_OWNER')")
    @PostMapping("/end")
    @Operation(summary = "End a vehicle trip",
               description = "Operator ends the active vehicle trip. Closes all passenger trips still active on this bus.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<VehicleTripResponse> endTrip(@RequestBody EndVehicleTripRequest request) {
        return ResponseEntity.ok(vehicleTripService.endTrip(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    @Operation(summary = "List vehicle trips",
               description = "Paginated. Filter by vehicleId, operatorId, status.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public Page<VehicleTripResponse> listTrips(
            @RequestParam(required = false) UUID vehicleId,
            @RequestParam(required = false) UUID operatorId,
            @RequestParam(required = false) VehicleTripStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return vehicleTripRepository.findFiltered(vehicleId, operatorId, status, pageable)
                .map(vt -> vehicleTripService.mapToResponse(vt));
    }

    @GetMapping("/{vehicleId}/active")
    @Operation(summary = "Get active trip for vehicle",
               description = "Returns the currently active vehicle trip, if any.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<?> getActiveTrip(@PathVariable UUID vehicleId) {
        VehicleTripResponse response = vehicleTripService.getActiveTrip(vehicleId);
        if (response == null || response.getTripId() == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }
}
