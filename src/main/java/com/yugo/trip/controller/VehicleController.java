package com.yugo.trip.controller;


import com.yugo.common.dto.trip.vehicle.VehicleCreateDTO;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.common.enums.vehicle.VehicleType;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.service.VehicleService;
import com.yugo.trip.util.VehicleFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Validated
@Tag(name = "Vehicles (Admin)", description = "Vehicle fleet management. ADMIN only.")
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a vehicle",
               description = "ADMIN, ORG_OWNER, or independent OPERATOR. Org users automatically assign to their org; independent operators own it themselves.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO createVehicle(@Valid @RequestBody VehicleCreateDTO dto,
                                    HttpServletRequest request) {
        UUID callerId = (UUID) request.getAttribute("userId");
        UUID orgId    = (UUID) request.getAttribute("orgId");
        String role   = (String) request.getAttribute("userRole");
        Vehicle vehicle = vehicleService.createVehicle(dto, orgId, callerId, role);
        return mapToDTO(vehicle);
    }

    @GetMapping("/org/{orgId}")
    @Operation(summary = "List vehicles by org", description = "Fleet view for an org. ADMIN or org member.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public List<VehicleDTO> getVehiclesByOrg(@PathVariable UUID orgId) {
        return vehicleService.getVehiclesByOrg(orgId).stream().map(this::mapToDTO).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get vehicle by ID", security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO getVehicle(@PathVariable UUID id) {
        Vehicle vehicle = vehicleService.getVehicleById(id);
        return mapToDTO(vehicle);
    }



    @GetMapping
    @Operation(summary = "List all vehicles", description = "Filterable by status and type. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public Page<VehicleDTO> getAllVehicles(
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) VehicleType vehicleType,
            @PageableDefault Pageable pageable) {

        VehicleFilter filter = new VehicleFilter(status, vehicleType);
        return vehicleService.getAllVehicles(pageable, filter)
                .map(this::mapToDTO);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete vehicle", security = @SecurityRequirement(name = "bearerAuth"))
    public void deleteVehicle(@PathVariable String id) {
        vehicleService.deleteVehicle(
                UUID.fromString(id)
        );
    }


    @PatchMapping("/{id}/status")
    @Operation(summary = "Update vehicle status", description = "Set vehicle as ACTIVE, INACTIVE, or MAINTENANCE. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO updateVehicleStatus(
            @PathVariable UUID id,
            @RequestParam @NotNull VehicleStatus status) {

        Vehicle vehicle = vehicleService.updateVehicleStatus(id, status);
        return mapToDTO(vehicle);
    }

    private VehicleDTO mapToDTO(Vehicle vehicle) {
        return VehicleDTO.builder()
                .vehicleId(vehicle.getVehicleId())
                .registrationNumber(vehicle.getRegistrationNumber())
                .vehicleType(vehicle.getVehicleType())
                .make(vehicle.getMake())
                .model(vehicle.getModel())
                .year(vehicle.getYear())
                .capacity(vehicle.getCapacity())
                .fuelType(vehicle.getFuelType())
                .status(vehicle.getStatus())
                .lastMaintenanceDate(vehicle.getLastMaintenanceDate())
                .nextMaintenanceDate(vehicle.getNextMaintenanceDate())
                .currentAssignmentId(vehicle.getCurrentAssignmentId())
                .createdAt(vehicle.getCreatedAt())
                .updatedAt(vehicle.getUpdatedAt())
                .orgId(vehicle.getOrgId())
                .ownerUserId(vehicle.getOwnerUserId())
                .build();
    }
}
