package com.yugo.trip.repository;

import com.yugo.trip.entity.TapEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TapEventRepository extends JpaRepository<TapEvent, UUID> {
    boolean existsByTripIdAndType(UUID tripId, String type);
}
