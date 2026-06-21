package com.yugo.trip.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class StartTripRequest {
    @NotNull
    private UUID routeId;

    @NotBlank
    private String method; // NFC/QR
    private double lat;
    private double lon;
    @NotBlank
    private String deviceId; // matches TapDevice.deviceId (String identifier, e.g. "conductor-001")
    @NotBlank
    private String token;

    private UUID startStopId; // optional, defaults to first stop of route
}

