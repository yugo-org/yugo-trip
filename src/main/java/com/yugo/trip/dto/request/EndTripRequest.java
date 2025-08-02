package com.yugo.trip.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class EndTripRequest {
    private double lat;
    private double lon;

    @NotNull
    private String method;


    private UUID deviceId;

    private UUID endStopId; // optional, if not provided, the trip ends at the last stop of the route
}