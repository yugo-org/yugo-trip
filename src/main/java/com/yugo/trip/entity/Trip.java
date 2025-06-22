package com.yugo.trip.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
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

    @Column(nullable = false)
    private double baseFare;

    private double discountedFare;

    @Enumerated(EnumType.STRING)
    private TripStatus tripStatus;

    @CreationTimestamp
    private Instant startedAt;

    private Instant completedAt;

    @UpdateTimestamp
    private Instant lastUpdatedAt;

    private Instant lastHeartbeatAt;
}