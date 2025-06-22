package com.yugo.trip.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.Instant;

@Data
@Builder
public class TripResponse {
    private UUID tripId;
    private String status;
    private double baseFare;
    private double discountedFare;
    private Instant startedAt;
    private Instant completedAt;
}