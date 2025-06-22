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

    @Column(nullable = false)
    private UUID startStopId;

    private UUID endStopId;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal baseFare;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal discountedFare;

    @Column(name = "estimated_distance", nullable = false, precision = 8, scale = 2)
    private BigDecimal distance;

    @Enumerated(EnumType.STRING)
    private TripStatus status;

    @CreationTimestamp
    private Instant startedAt;

    private Instant completedAt;

    @Column(name = "last_heartbeat")
    private Instant lastHeartbeatAt;
}