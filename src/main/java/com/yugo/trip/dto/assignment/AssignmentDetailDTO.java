package com.yugo.trip.dto.assignment;

import com.yugo.common.dto.route.RouteWithStopsResponse;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.trip.dto.shift.ShiftDTO;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;


@Data
@Builder
public class AssignmentDetailDTO {
    private UUID assignmentId;
    private VehicleDTO vehicle;
    private RouteWithStopsResponse route;
    private ShiftDTO shift;
    private String notes;
}
