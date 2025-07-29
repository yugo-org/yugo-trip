package com.yugo.trip.dto.vehicle;

import com.yugo.trip.entity.enums.FuelType;
import com.yugo.trip.entity.enums.VehicleStatus;
import com.yugo.trip.entity.enums.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleDTO {
    private UUID vehicleId;
    private String registrationNumber;
    private VehicleType vehicleType;
    private String make;
    private String model;
    private Integer year;
    private Integer capacity;
    private FuelType fuelType;
    private VehicleStatus status;
    private LocalDate lastMaintenanceDate;
    private LocalDate nextMaintenanceDate;
    private UUID currentAssignmentId;
    private Instant createdAt;
    private Instant updatedAt;
}