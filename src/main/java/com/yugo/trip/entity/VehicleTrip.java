package com.yugo.trip.entity;


import com.yugo.common.enums.vehicle.VehicleTripStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "vehicle_trips")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleTrip {
    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "uuid2")
    @Column(name = "vehicle_trip_id")
    private UUID id;

    @Column(name = "vehicle_id", nullable = false)
    private UUID vehicleId;

    @Column(name = "operator_id", nullable = false)
    private UUID operatorId;

    @Column(name = "route_id", nullable = false)
    private UUID routeId;

    @Column(name = "assignment_id")
    private UUID assignmentId;

    @Column(name = "scheduled_start")
    private OffsetDateTime scheduledStart;

    @Column(name = "actual_start", nullable = false)
    private OffsetDateTime actualStart;

    @Column(name = "actual_end")
    private OffsetDateTime actualEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleTripStatus status;

    @Column(name = "current_stop_id")
    private UUID currentStopId;

    @Column(name = "next_stop_id")
    private UUID nextStopId;

    @Column(name = "last_updated", nullable = false)
    private OffsetDateTime lastUpdated;

    private String notes;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
}