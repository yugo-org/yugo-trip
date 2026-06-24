package com.yugo.trip.repository;

import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.common.enums.vehicle.VehicleType;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID>, JpaSpecificationExecutor<Vehicle> {
    Optional<Vehicle> findByRegistrationNumber(String registrationNumber);

    List<Vehicle> findByStatus(VehicleStatus status);

    List<Vehicle> findByVehicleType(VehicleType vehicleType);

    @Query("SELECT v FROM Vehicle v WHERE v.nextMaintenanceDate <= CURRENT_DATE")
    List<Vehicle> findVehiclesDueForMaintenance();

    boolean existsByRegistrationNumber(String registrationNumber);

    List<Trip> findAllByVehicleIdAndStatus(UUID vehicleId, VehicleStatus status);

    List<Vehicle> findByOrgId(UUID orgId);

    List<Vehicle> findByOwnerUserId(UUID ownerUserId);
}
