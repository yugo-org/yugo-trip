package com.yugo.trip.controller;

import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.service.TripService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/trips")
@Tag(name = "Admin Trip Management")
@RequiredArgsConstructor
public class AdminTripController {
    private final TripService tripService;

    @GetMapping
    @Operation(summary = "List all trips with pagination")
    public Page<TripResponse> getAllTrips(Pageable pageable) {
        return tripService.getAllTrips(pageable);
    }
}