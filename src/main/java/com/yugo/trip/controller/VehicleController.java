package com.yugo.trip.controller;

import com.yugo.common.dto.trip.vehicle.VehicleCreateDTO;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.dto.trip.vehicle.VehicleSummaryDTO;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Validated
@Tag(name = "Vehicles", description = "Fleet management. Registration requires ADMIN/ORG_OWNER/OPERATOR. List/detail require authentication.")
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','OPERATOR')")
    @Operation(summary = "Register a vehicle",
               description = "ADMIN, ORG_OWNER, or OPERATOR. Org users auto-assign to their org.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO createVehicle(@Valid @RequestBody VehicleCreateDTO dto,
                                    HttpServletRequest request) {
        UUID callerId = (UUID) request.getAttribute("userId");
        UUID orgId    = (UUID) request.getAttribute("orgId");
        String role   = (String) request.getAttribute("userRole");
        return mapToDTO(vehicleService.createVehicle(dto, orgId, callerId, role));
    }

    @GetMapping
    @Operation(summary = "List vehicles",
               description = "Paginated. Filter by status, vehicleType, orgId. ADMIN sees all; operators see their org fleet.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public Page<VehicleSummaryDTO> listVehicles(
            @RequestParam(required = false) VehicleStatus status,
            @RequestParam(required = false) VehicleType vehicleType,
            @RequestParam(required = false) UUID orgId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        VehicleFilter filter = new VehicleFilter(status, vehicleType, orgId);
        return vehicleService.getAllVehicles(pageable, filter).map(this::mapToSummary);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get vehicle detail",
               description = "Full vehicle info including maintenance dates, assignment, and ownership.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO getVehicle(@PathVariable UUID id) {
        return mapToDTO(vehicleService.getVehicleById(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER')")
    @Operation(summary = "Update vehicle status",
               description = "Set ACTIVE, INACTIVE, or MAINTENANCE.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public VehicleDTO updateVehicleStatus(@PathVariable UUID id,
                                          @RequestParam @NotNull VehicleStatus status) {
        return mapToDTO(vehicleService.updateVehicleStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete vehicle", security = @SecurityRequirement(name = "bearerAuth"))
    public void deleteVehicle(@PathVariable UUID id) {
        vehicleService.deleteVehicle(id);
    }

    private VehicleSummaryDTO mapToSummary(Vehicle v) {
        return VehicleSummaryDTO.builder()
                .vehicleId(v.getVehicleId())
                .registrationNumber(v.getRegistrationNumber())
                .vehicleType(v.getVehicleType())
                .status(v.getStatus())
                .capacity(v.getCapacity())
                .orgId(v.getOrgId())
                .ownerUserId(v.getOwnerUserId())
                .build();
    }

    private VehicleDTO mapToDTO(Vehicle v) {
        return VehicleDTO.builder()
                .vehicleId(v.getVehicleId())
                .registrationNumber(v.getRegistrationNumber())
                .vehicleType(v.getVehicleType())
                .make(v.getMake())
                .model(v.getModel())
                .year(v.getYear())
                .capacity(v.getCapacity())
                .fuelType(v.getFuelType())
                .status(v.getStatus())
                .lastMaintenanceDate(v.getLastMaintenanceDate())
                .nextMaintenanceDate(v.getNextMaintenanceDate())
                .currentAssignmentId(v.getCurrentAssignmentId())
                .createdAt(v.getCreatedAt())
                .updatedAt(v.getUpdatedAt())
                .orgId(v.getOrgId())
                .ownerUserId(v.getOwnerUserId())
                .build();
    }
}
