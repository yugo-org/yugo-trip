package com.yugo.trip.dto.assignment;

import com.yugo.common.dto.route.RouteResponse;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class AssignmentDetailDTO {
    private UUID assignmentId;
    private UUID driverId;
    private UUID conductorId;
    private VehicleDTO vehicle;
    private RouteResponse route;
    private Instant startTime;
    private Instant endTime;
    private String notes;
}
