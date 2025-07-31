package com.yugo.trip.repository;

import com.yugo.trip.dto.response.TripResponse;
import com.yugo.trip.entity.TapEvent;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.entity.enums.TripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.net.ContentHandler;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripRepository extends JpaRepository<Trip, UUID> {
    Optional<Trip> findByUserIdAndStatus(UUID userId, TripStatus status);

    // Add these new methods:
    Page<Trip> findAll(Pageable pageable);

    @Query("SELECT t FROM Trip t WHERE t.status = :status AND t.lastHeartbeat < :threshold")
    List<Trip> findAbandonedTrips(@Param("status") TripStatus status,
                                  @Param("threshold") Instant threshold);

    @Query("SELECT t FROM Trip t WHERE t.status = 'ACTIVE' AND t.startedAt < :expirationThreshold")
    List<Trip> findActiveTripsStartedBefore(@Param("expirationThreshold") Instant expirationThreshold);

    List<Trip> findAllByStatus(TripStatus status);

    Page<Trip> findTripsByUserId(UUID userId, Pageable pageable);

    @Query("SELECT t FROM Trip t WHERE t.vehicleId = :vehicleId")
    List<Trip> findByVehicleId(UUID vehicleId);
}