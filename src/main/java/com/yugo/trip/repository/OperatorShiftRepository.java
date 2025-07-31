package com.yugo.trip.repository;

import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.entity.enums.OperatorShiftStatus;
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
public interface OperatorShiftRepository extends JpaRepository<OperatorShift, UUID> {

    @Query("SELECT CASE WHEN COUNT(os) > 0 THEN TRUE ELSE FALSE END " +
            "FROM OperatorShift os " +
            "WHERE os.operatorId = :operatorId " +
            "AND os.status IN ('SCHEDULED', 'IN_PROGRESS') " +
            "AND ((:startTime BETWEEN os.startTime AND os.endTime) " +
            "OR (:endTime BETWEEN os.startTime AND os.endTime) " +
            "OR (os.startTime BETWEEN :startTime AND :endTime))")
    boolean existsOverlappingShift(
            @Param("operatorId") UUID operatorId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Query("SELECT CASE WHEN COUNT(os) > 0 THEN TRUE ELSE FALSE END " +
            "FROM OperatorShift os " +
            "WHERE os.operatorId = :operatorId " +
            "AND os.status = :status " +
            "AND os.startTime <= :endTime " +
            "AND os.endTime >= :startTime")
    boolean existsByOperatorIdAndStatusAndTimeRange(
            @Param("operatorId") UUID operatorId,
            @Param("status") OperatorShiftStatus status,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Modifying
    @Query("UPDATE OperatorShift os " +
            "SET os.status = 'IN_PROGRESS' " +
            "WHERE os.status = 'SCHEDULED' " +
            "AND os.startTime <= :now")
    void activateStartedShifts(@Param("now") Instant now);

    @Modifying
    @Query("UPDATE OperatorShift os " +
            "SET os.status = 'COMPLETED' " +
            "WHERE os.status = 'IN_PROGRESS' " +
            "AND os.endTime <= :now")
    void completeEndedShifts(@Param("now") Instant now);

    List<OperatorShift> findByOperatorId(UUID operatorId);


    List<OperatorShift> findByOperatorIdAndStartTimeAfter(
            UUID operatorId,
            Instant startTime
    );

    List<OperatorShift> findByOperatorIdAndEndTimeBefore(
            UUID operatorId,
            Instant endTime
    );


        @Query("SELECT os FROM OperatorShift os " +
                "WHERE os.operatorId = :operatorId " +
                "AND os.startTime <= :endTime " +
                "AND os.endTime >= :startTime")
        List<OperatorShift> findShiftsForOperatorInTimeRange(
                @Param("operatorId") UUID operatorId,
                @Param("startTime") Instant startTime,
                @Param("endTime") Instant endTime
        );

    @Modifying
    @Query("UPDATE OperatorShift os " +
            "SET os.status = 'ACTIVE' " +
            "WHERE os.operatorId = :operatorId " +
            "AND os.startTime <= :assignmentStart " +
            "AND os.endTime >= :assignmentEnd " +
            "AND os.status = 'SCHEDULED'")
    int activateShiftsForAssignment(
            @Param("operatorId") UUID operatorId,
            @Param("assignmentStart") Instant assignmentStart,
            @Param("assignmentEnd") Instant assignmentEnd,
            @Param("now") Instant now
    );

    @Query("SELECT os FROM OperatorShift os " +
            "WHERE os.operatorId = :operatorId " +
            "AND os.startTime >= :dayStart " +
            "AND os.startTime < :dayEnd " +
            "ORDER BY os.startTime DESC")
    Optional<OperatorShift> findByOperatorIdAndStartTimeBetween(
            @Param("operatorId") UUID operatorId,
            @Param("dayStart") Instant dayStart,
            @Param("dayEnd") Instant dayEnd
    );
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM OperatorShift s WHERE s.startTime >= :startOfDay AND s.startTime < :endOfDay")
    boolean existsByStartTimeBetween(@Param("startOfDay") Instant startOfDay, @Param("endOfDay") Instant endOfDay);

    List<OperatorShift> findAllByOperatorIdAndStartTimeBetween(UUID operatorId, Instant from, Instant to);
}
