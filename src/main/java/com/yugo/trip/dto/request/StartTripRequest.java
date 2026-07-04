package com.yugo.trip.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class StartTripRequest {
    @NotNull
    // Passenger the trip belongs to, set by a conductor/operator tapping on their behalf
    // (survives the gateway, unlike X-User-Id). Ignored for passenger self-service.
    private UUID passengerUserId;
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

