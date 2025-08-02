package com.yugo.trip.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class TripResponse {
    private UUID tripId;
    private UUID deviceId;
    private String status;
    private BigDecimal baseFare;
    private BigDecimal discountedFare;
    private Instant startedAt;
    private Instant completedAt;
}