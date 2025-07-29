package com.yugo.trip.entity;


import com.yugo.trip.entity.enums.OperatorShiftStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CurrentTimestamp;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "operator_shifts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperatorShift {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID shiftId;

    @Column(name = "operator_id", nullable = false)
    private UUID operatorId; // Soft reference to the operator entity

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private OperatorShiftStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CurrentTimestamp
    private Instant createdAt;


}
