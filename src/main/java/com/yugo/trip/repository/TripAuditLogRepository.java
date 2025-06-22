package com.yugo.trip.repository;

import com.yugo.trip.entity.TripAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TripAuditLogRepository extends JpaRepository<TripAuditLog, UUID> {
    List<TripAuditLog> findByTripIdOrderByCreatedAtDesc(UUID tripId);
}