package com.yugo.trip.exception;

import jakarta.validation.constraints.NotNull;

public class InvalidTapException extends Throwable {
    @NotNull
    private String message;

    public InvalidTapException(@NotNull String message) {
        this.message = message;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
