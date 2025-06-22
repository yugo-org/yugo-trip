package com.yugo.trip.repository;

import com.yugo.trip.entity.FareAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FareAdjustmentRepository extends JpaRepository<FareAdjustment, UUID> {
    List<FareAdjustment> findByTripId(UUID tripId);
}
