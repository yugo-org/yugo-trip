package com.yugo.trip.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class StartTripRequest {
    // Passenger the trip belongs to, set by a conductor/operator tapping on their behalf
    // (survives the gateway, unlike X-User-Id). Optional: a scanned ticket carries its
    // own owner, so the server takes the passenger from the verified token instead.
    private UUID passengerUserId;

    /** Set by the server when the scanned token was a ticket — fare is drawn from it. */
    private UUID holdId;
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

