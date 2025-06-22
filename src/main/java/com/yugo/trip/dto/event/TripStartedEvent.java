package com.yugo.trip.dto.event;

import java.util.UUID;

public record TripStartedEvent(
        UUID tripId,
        UUID userId
) {}