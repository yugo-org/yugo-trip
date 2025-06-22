package com.yugo.trip.repository;

import com.yugo.trip.entity.TapEvent;
import com.yugo.trip.entity.Trip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripRepository extends JpaRepository<TapEvent, UUID> {
    Optional<Trip> findByUserIdAndStatus(UUID userId, String status);
    Page<TapEvent> findAll(Pageable pageable);
}
