package com.yugo.trip.controller;


import com.yugo.trip.config.security.CurrentUser;
import com.yugo.trip.dto.request.EndTripRequest;
import com.yugo.trip.dto.request.StartTripRequest;
import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.exception.InvalidTapException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.yugo.trip.service.TripService;

import java.util.UUID;

@RestController
@RequestMapping("/api/trips")
@Tag(name = "Trip Management")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    @PostMapping("/start")
    @Operation(summary = "Start a new trip")
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse startTrip(@Valid @RequestBody StartTripRequest request,
                                  @CurrentUser UUID userId) throws InvalidTapException {
        return tripService.startTrip(request, userId);
    }


    @PostMapping("/{tripId}/end")
    @Operation(summary = "End an ongoing trip")
    public TripResponse endTrip(
            @PathVariable UUID tripId,
            @Valid @RequestBody EndTripRequest endTripRequest,
            @RequestHeader("X-User-ID") UUID userId) throws InvalidTapException {

        return tripService.endTrip(tripId, endTripRequest, userId);
    }

    @GetMapping("/active")
    @Operation(summary = "Get active trip for the user")
    public TripResponse getActiveTrip(@CurrentUser UUID userId) {
        return tripService.getActiveTrip(userId);
    }


}
