package com.yugo.trip.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@FeignClient(name = "route-service", url = "${external.services.route.url}")
public interface RouteServiceClient {
    @GetMapping("/routes/{routeId}/fare")
    double calculateFare(
            @PathVariable UUID routeId,
            @RequestParam UUID startStopId,
            @RequestParam UUID endStopId
    );
}