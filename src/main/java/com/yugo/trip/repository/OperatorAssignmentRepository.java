package com.yugo.trip.repository;

import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OperatorAssignmentRepository extends JpaRepository<OperatorAssignment, UUID> {
    List<OperatorAssignment> findByOperatorId(UUID operatorId);

    List<OperatorAssignment> findByVehicle_VehicleId(UUID vehicleId);

    @Query("SELECT oa FROM OperatorAssignment oa " +
            "WHERE oa.operatorId = :operatorId " +
            "AND oa.status = 'ACTIVE' " +
            "AND CURRENT_TIMESTAMP BETWEEN oa.startTime AND COALESCE(oa.endTime, CURRENT_TIMESTAMP)")
    Optional<OperatorAssignment> findActiveAssignmentForOperator(@Param("operatorId") UUID operatorId);

    @Query("SELECT oa FROM OperatorAssignment oa " +
            "WHERE oa.vehicle.vehicleId = :vehicleId " +
            "AND oa.status = 'ACTIVE' " +
            "AND CURRENT_TIMESTAMP BETWEEN oa.startTime AND COALESCE(oa.endTime, CURRENT_TIMESTAMP)")
    List<OperatorAssignment> findActiveAssignmentsForVehicle(@Param("vehicleId") UUID vehicleId);

    @Query("SELECT oa FROM OperatorAssignment oa " +
            "WHERE oa.operatorId = :operatorId " +
            "AND oa.status = :status " +
            "AND CURRENT_TIMESTAMP BETWEEN oa.startTime AND COALESCE(oa.endTime, CURRENT_TIMESTAMP)")
    List<OperatorAssignment> findActiveAssignmentsByOperatorAndStatus(@Param("operatorId") UUID operatorId, @Param("status") AssignmentStatus status);

    @Query("SELECT oa FROM OperatorAssignment oa " +
            "WHERE oa.status = :status " +
            "AND CURRENT_TIMESTAMP BETWEEN oa.startTime AND COALESCE(oa.endTime, CURRENT_TIMESTAMP)")
    List<OperatorAssignment> findActiveAssignmentsByStatus(@Param("status") AssignmentStatus status);

    @Query("SELECT CASE WHEN COUNT(oa) > 0 THEN TRUE ELSE FALSE END " +
            "FROM OperatorAssignment oa " +
            "WHERE oa.operatorId = :operatorId " +
            "AND oa.status IN ('SCHEDULED', 'ACTIVE') " +
            "AND ((:startTime BETWEEN oa.startTime AND COALESCE(oa.endTime, :startTime)) " +
            "OR (:endTime BETWEEN oa.startTime AND COALESCE(oa.endTime, :endTime)) " +
            "OR (oa.startTime BETWEEN :startTime AND :endTime))")
    boolean existsOverlappingAssignment(
            @Param("operatorId") UUID operatorId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Modifying
    @Query("UPDATE OperatorAssignment oa " +
            "SET oa.status = 'ACTIVE' " +
            "WHERE oa.status = 'SCHEDULED' " +
            "AND oa.startTime <= :now " +
            "AND (oa.endTime IS NULL OR oa.endTime >= :now)")  // Add this condition
    int activateScheduledAssignments(@Param("now") Instant now);

    @Modifying
    @Query("UPDATE OperatorAssignment oa " +
            "SET oa.status = 'COMPLETED', oa.endTime = :now " +
            "WHERE oa.status = 'ACTIVE' " +
            "AND oa.endTime IS NOT NULL " +
            "AND oa.endTime <= :now")
    int completeEndedAssignments(@Param("now") Instant now);

    List<OperatorAssignment> findByOperatorIdAndStatus(
            UUID operatorId,
            AssignmentStatus status
    );

    List<OperatorAssignment> findAllByStatusAndStartTimeBeforeAndEndTimeAfter(
            AssignmentStatus status,
            Instant startTimeThreshold,
            Instant endTimeThreshold
    );


    @Query("SELECT oa FROM OperatorAssignment oa " +
            "WHERE oa.status = :status " +
            "AND (oa.endTime IS NULL OR oa.endTime > :currentTime)")
    List<OperatorAssignment> findByStatusAndEndTimeAfter(
            @Param("status") AssignmentStatus status,
            @Param("currentTime") Instant currentTime
    );

    @Query("SELECT oa FROM OperatorAssignment oa WHERE oa.status = 'ACTIVE' AND CURRENT_TIMESTAMP BETWEEN oa.startTime AND COALESCE(oa.endTime, CURRENT_TIMESTAMP)")
    List<OperatorAssignment> findActiveAssignments();

    @Query("SELECT oa FROM OperatorAssignment oa WHERE oa.operatorId = :operatorId " +
            "AND oa.startTime <= :shiftEnd AND (oa.endTime IS NULL OR oa.endTime >= :shiftStart)")
    List<OperatorAssignment> findByOperatorIdAndTimeOverlap(
            @Param("operatorId") UUID operatorId,
            @Param("shiftStart") Instant shiftStart,
            @Param("shiftEnd") Instant shiftEnd);
}
