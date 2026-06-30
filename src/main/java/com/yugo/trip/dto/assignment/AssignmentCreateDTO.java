package com.yugo.trip.dto.assignment;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class AssignmentCreateDTO {
    @NotNull
    private UUID driverId;

    private UUID conductorId;

    @NotNull
    private UUID vehicleId;

    @NotNull
    private UUID routeId;

    @NotNull
    private Instant startTime;

    private Instant endTime;

    private String notes;
}
