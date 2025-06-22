// TripCompletedEvent.java
package com.yugo.trip.dto.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TripCompletedEvent(
        UUID tripId,
        UUID userId,
        BigDecimal finalFare,
        Instant completedAt
) {}