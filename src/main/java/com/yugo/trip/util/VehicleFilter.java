package com.yugo.trip.util;

import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.common.enums.vehicle.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class VehicleFilter {
    private final VehicleStatus status;
    private final VehicleType vehicleType;

    public static VehicleFilterBuilder builder() {
        return new VehicleFilterBuilder();
    }

    public static class VehicleFilterBuilder {
        private VehicleStatus status;
        private VehicleType vehicleType;

        public VehicleFilterBuilder status(VehicleStatus status) {
            this.status = status;
            return this;
        }

        public VehicleFilterBuilder vehicleType(VehicleType vehicleType) {
            this.vehicleType = vehicleType;
            return this;
        }

        public VehicleFilter build() {
            return new VehicleFilter(status, vehicleType);
        }
    }
}
