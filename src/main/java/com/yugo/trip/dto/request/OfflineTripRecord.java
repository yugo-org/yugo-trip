package com.yugo.trip.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class OfflineTripRecord {
    /** Client-generated UUID — idempotency key. Duplicate = skip, return success. */
    @NotNull
    private UUID clientTripUuid;
    @NotNull
    private UUID userId;
    @NotNull
    private UUID routeId;
    @NotNull
    private UUID boardStopId;
    private UUID alightStopId;
    @NotNull
    @Min(1)
    private BigDecimal fareNpr;
    @NotNull
    private Instant boardedAt;
}
