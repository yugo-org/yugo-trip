// TripCompletedEvent.java
package com.yugo.trip.dto;

import java.time.Instant;
import java.util.UUID;

public record TripCompletedEvent(
        UUID tripId,
        UUID userId,
        double finalFare,
        Instant completedAt
) {}