package com.yugo.trip.entity;

import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.entity.enums.AssignmentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "operator_assignments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperatorAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID assignmentId;

    @Column(name = "operator_id", nullable = false)
    private UUID operatorId;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(name = "assignment_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AssignmentType assignmentType;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private AssignmentStatus status= AssignmentStatus.SCHEDULED;

    @Column(name = "route_id")
    private UUID routeId;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_at")
    private Instant createdAt;
}
