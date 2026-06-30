package com.yugo.trip.util;

import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.common.enums.vehicle.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class VehicleFilter {
    private final VehicleStatus status;
    private final VehicleType vehicleType;
    private final UUID orgId;
}
