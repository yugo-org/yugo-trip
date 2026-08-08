package com.yugo.trip.exception;

import jakarta.validation.constraints.NotNull;

/**
 * Extends RuntimeException so Spring's @ExceptionHandler maps it to a 400. As a bare
 * Throwable it was wrapped in IllegalStateException and surfaced as a 500.
 */
public class InvalidTapException extends RuntimeException {

    public InvalidTapException(@NotNull String message) {
        super(message);
    }
}
