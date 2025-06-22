package com.yugo.trip.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

@Service
public class TripMetricsService {
    private final MeterRegistry registry;
    private Counter startedTripsCounter;

    public TripMetricsService(MeterRegistry registry) {
        this.registry = registry;
    }

    @PostConstruct
    public void init() {
        startedTripsCounter = registry.counter("trips.started.count");
    }

    public void incrementStartedTrips() {
        startedTripsCounter.increment();
    }
}