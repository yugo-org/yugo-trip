package com.yugo.trip.dto.assignment;

import com.yugo.trip.entity.enums.AssignmentType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class AssignmentCreateDTO {
    @NotNull
    private UUID operatorId;

    @NotNull
    private UUID vehicleId;

    @NotNull
    private AssignmentType assignmentType;

    @NotNull
    @FutureOrPresent
    private Instant startTime;

    @Future
    private Instant endTime;

    private UUID routeId;
    private String notes;
}
