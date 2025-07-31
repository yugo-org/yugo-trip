package com.yugo.trip.repository;

import com.yugo.common.enums.vehicle.VehicleTripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.yugo.trip.entity.VehicleTrip;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleTripRepository extends JpaRepository<VehicleTrip, UUID> {

    // Find active trip for vehicle
    Optional<VehicleTrip> findByVehicleIdAndStatus(UUID vehicleId, VehicleTripStatus status);

    // Find active trip for operator
    Optional<VehicleTrip> findByOperatorIdAndStatus(UUID operatorId, VehicleTripStatus status);

    // Find active trip for vehicle+operator combo
    Optional<VehicleTrip> findByVehicleIdAndOperatorIdAndStatus(
            UUID vehicleId, UUID operatorId, VehicleTripStatus status);

    // Find all active trips
    List<VehicleTrip> findAllByStatus(VehicleTripStatus status);

    List<VehicleTrip> findAllByVehicleId(UUID vehicleId);
}

