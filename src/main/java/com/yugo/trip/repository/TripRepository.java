package com.yugo.trip.repository;

import com.yugo.common.enums.TripStatus;
import com.yugo.trip.entity.Trip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripRepository extends JpaRepository<Trip, UUID> {
    Optional<Trip> findByUserIdAndStatus(UUID userId, TripStatus status);

    /** A rider's completed trips since a moment — used for daily capping and transfers. */
    List<Trip> findAllByUserIdAndStatusAndCompletedAtAfter(
            UUID userId, TripStatus status, java.time.Instant since);

    // Add these new methods:
    Page<Trip> findAll(Pageable pageable);

    @Query("SELECT t FROM Trip t WHERE t.status = :status AND t.lastHeartbeat < :threshold")
    List<Trip> findAbandonedTrips(@Param("status") TripStatus status,
                                  @Param("threshold") Instant threshold);

    @Query("SELECT t FROM Trip t WHERE t.status = com.yugo.common.enums.TripStatus.STARTED AND t.startedAt < :expirationThreshold")
    List<Trip> findActiveTripsStartedBefore(@Param("expirationThreshold") Instant expirationThreshold);

    List<Trip> findAllByStatus(TripStatus status);

    Page<Trip> findTripsByUserId(UUID userId, Pageable pageable);

    /** Rides paid for out of one travel ticket, newest first — the ticket's usage history. */
    Page<Trip> findByHoldIdOrderByStartedAtDesc(UUID holdId, Pageable pageable);

    @Query("SELECT t FROM Trip t WHERE t.vehicleId = :vehicleId")
    List<Trip> findByVehicleId(UUID vehicleId);

    @Query("SELECT t FROM Trip t WHERE t.vehicleId = :deviceId AND t.status = :tripStatus")
    List<Trip> findAllByDeviceIdAndStatus(UUID deviceId, TripStatus tripStatus);

    @Query("SELECT t FROM Trip t WHERE t.vehicleId = :vehicleId AND t.status = :status")
    List<Trip> findAllByVehicleIdAndStatus(UUID vehicleId, TripStatus status);

    boolean existsByClientTripUuid(UUID clientTripUuid);

    @Query("""
        SELECT t FROM Trip t
        WHERE (:userId IS NULL OR t.userId = :userId)
        AND (:vehicleId IS NULL OR t.vehicleId = :vehicleId)
        AND (:status IS NULL OR t.status = :status)
        ORDER BY t.startedAt DESC
        """)
    Page<Trip> findFiltered(
        @Param("userId") UUID userId,
        @Param("vehicleId") UUID vehicleId,
        @Param("status") TripStatus status,
        Pageable pageable
    );

    @Query("SELECT t FROM Trip t WHERE t.vehicleId IN :vehicleIds AND t.startedAt >= :from AND t.startedAt <= :to")
    List<Trip> findByVehicleIdsAndStartedAtBetween(
            @Param("vehicleIds") List<UUID> vehicleIds,
            @Param("from") Instant from,
            @Param("to") Instant to);
}