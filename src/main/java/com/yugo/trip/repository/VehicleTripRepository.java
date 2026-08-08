package com.yugo.trip.repository;

import com.yugo.common.enums.vehicle.VehicleTripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.yugo.trip.entity.VehicleTrip;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleTripRepository extends JpaRepository<VehicleTrip, UUID> {

    Optional<VehicleTrip> findByVehicleIdAndStatus(UUID vehicleId, VehicleTripStatus status);

    Optional<VehicleTrip> findByOperatorIdAndStatus(UUID operatorId, VehicleTripStatus status);

    Optional<VehicleTrip> findByVehicleIdAndOperatorIdAndStatus(UUID vehicleId, UUID operatorId, VehicleTripStatus status);

    /** True if this operator has ever run this vehicle — used to authorize trip-detail access. */
    boolean existsByVehicleIdAndOperatorId(UUID vehicleId, UUID operatorId);

    List<VehicleTrip> findAllByStatus(VehicleTripStatus status);

    List<VehicleTrip> findAllByVehicleId(UUID vehicleId);

    @Query("""
        SELECT vt FROM VehicleTrip vt
        WHERE (:vehicleId  IS NULL OR vt.vehicleId  = :vehicleId)
          AND (:operatorId IS NULL OR vt.operatorId = :operatorId)
          AND (:status     IS NULL OR vt.status     = :status)
        """)
    Page<VehicleTrip> findFiltered(
            @Param("vehicleId")  UUID vehicleId,
            @Param("operatorId") UUID operatorId,
            @Param("status")     VehicleTripStatus status,
            Pageable pageable);

    /** The caller's in-progress run — as driver OR conductor. */
    @Query("""
        SELECT vt FROM VehicleTrip vt
        WHERE vt.status = :status
          AND (vt.operatorId = :userId OR vt.conductorId = :userId)
        ORDER BY vt.actualStart DESC
        """)
    java.util.List<VehicleTrip> findActiveForUser(
            @Param("userId") UUID userId,
            @Param("status") VehicleTripStatus status);
}
