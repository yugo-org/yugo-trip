package com.yugo.trip.dto.request;


import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class StartTripRequest {
    @NotNull
    private UUID walletId;

    @NotNull
    private UUID routeId;

    @NotNull
    private UUID startStopId;

    @NotNull
    private String method; // NFC/QR
}
