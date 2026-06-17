package com.yugo.trip.controller;


import com.yugo.common.dto.trip.vehicle.VehicleCreateDTO;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.common.enums.vehicle.VehicleType;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.service.VehicleService;
import com.yugo.trip.util.VehicleFilter;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Hidden
@RestController
@RequestMapping("/api/v1/vehicles")
@RequiredArgsConstructor
@Validated
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleDTO createVehicle(@Valid @RequestBody VehicleCreateDTO dto) {
        Vehicle vehicle = vehicleService.createVehicle(dto);
        return mapToDTO(vehicle);
    }

    @GetMapping("/{id}")
    public VehicleDTO getVehicle(@PathVariable UUID id) {
        Vehicle vehicle = vehicleService.getVehicleById(id);
        return mapToDTO(vehicle);
    }



    @GetMapping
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
    public void deleteVehicle(@PathVariable String id) {
        vehicleService.deleteVehicle(
                UUID.fromString(id)
        );
    }


    @PatchMapping("/{id}/status")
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
                .build();
    }
}
