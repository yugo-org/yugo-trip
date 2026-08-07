package com.yugo.trip.dto.response;

/** Result of a single tap; the backend decides whether it was an entry or exit. */
public record TapResponse(String action, TripResponse trip) {
    // action: "IN" (trip started) | "OUT" (trip ended, fare settled)
}
