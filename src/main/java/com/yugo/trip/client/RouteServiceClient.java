package com.yugo.trip.client;

import com.yugo.common.dto.route.FareCalculation;
import com.yugo.common.dto.route.RouteStopResponse;
import com.yugo.common.dto.route.RouteWithStopsResponse;
import com.yugo.common.dto.route.StopDTO;
import com.yugo.common.enums.UserType;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;


import java.util.List;
import java.util.UUID;
@FeignClient(name = "yugo-route", url = "${external.services.route.url}")
public interface RouteServiceClient {

    @GetMapping("/api/v1/stops/nearest")
    StopDTO getNearestStop(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(required = false) UUID routeId
    );

    @GetMapping("/api/v1/fares/calculate")
    FareCalculation calculateFare(
            @RequestParam UUID routeId,
            @RequestParam UUID fromStopId,
            @RequestParam UUID toStopId,
            @RequestParam UserType userType
    );

    @GetMapping("/api/v1/routes/{routeId}/stops")
    List<RouteStopResponse> getRouteStops(
            @PathVariable UUID routeId
    );


    @GetMapping("/api/v1/routes/{routeId}/with-stops")
    RouteWithStopsResponse getRouteStopsByRouteId(
            @PathVariable UUID routeId);

}
