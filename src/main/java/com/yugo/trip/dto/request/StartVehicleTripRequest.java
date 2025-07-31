package com.yugo.trip.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StartVehicleTripRequest {
    @NotNull(message = "Vehicle ID is required")
    private UUID vehicleId;

    @NotNull(message = "Operator ID is required")
    private UUID operatorId;

    @NotNull(message = "Route ID is required")
    private UUID routeId;

    private UUID assignmentId;  // Optional assignment reference
}