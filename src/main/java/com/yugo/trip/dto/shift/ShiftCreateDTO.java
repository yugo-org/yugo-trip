package com.yugo.trip.dto.shift;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class ShiftCreateDTO {
    @NotNull
    private UUID operatorId;

    @NotNull
    @FutureOrPresent
    private Instant startTime;

    @NotNull
    @Future
    private Instant endTime;
}
