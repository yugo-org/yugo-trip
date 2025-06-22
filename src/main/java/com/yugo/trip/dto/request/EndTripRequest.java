package com.yugo.trip.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class EndTripRequest {
    @NotNull
    private UUID endStopId;

    @NotNull
    private String method;
}