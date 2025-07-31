package com.yugo.trip.dto.request;


import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class StartTripRequest {
    @NotNull
    private UUID routeId;

//    private UUID startStopId; //optional

    @NotNull
    private String method; // NFC/QR
    private double lat;
    private  double lon;
    @NotNull
    private UUID deviceId;
    @NotNull
    private String token;

    private UUID startStopId; //mock// optional, if not provided, the trip starts at the first stop of the route

}

