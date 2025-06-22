package com.yugo.trip.entity;


import com.yugo.trip.entity.enums.FareAdjustmentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fare_adjustments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FareAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "adjustment_id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private FareAdjustmentType type;

    @Column(name = "amount", nullable = false, precision = 8, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason", nullable = true)
    private String reason;

    @Column(name = "applied_at", nullable = false)
    private Instant appliedAt;


}
