package com.yugo.trip.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.yugo.trip.entity.enums.TripStatus;

@Entity
@Table(name = "trips")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Trip {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "trip_id", nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID walletId;

    @Column(nullable = false)
    private UUID routeId;

    @Column(nullable = true)
    private UUID vehicleId;

    @Column(nullable = false)
    private UUID startStopId;

    @Column(nullable = true)
    private UUID endStopId;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal baseFare;

    @Column(precision = 8, scale = 2)
    private BigDecimal discountedFare;

    @Column(name = "estimated_distance", precision = 8, scale = 2)
    private BigDecimal estimatedDistance;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TripStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant startedAt;

    private Instant completedAt;

    @Column(name = "last_heartbeat")
    private Instant lastHeartbeat;
}