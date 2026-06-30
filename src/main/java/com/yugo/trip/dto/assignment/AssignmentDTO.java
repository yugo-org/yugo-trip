package com.yugo.trip.dto.assignment;

import com.yugo.trip.entity.enums.AssignmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentDTO {
    private UUID assignmentId;
    private UUID driverId;
    private UUID conductorId;
    private UUID vehicleId;
    private UUID routeId;
    private Instant startTime;
    private Instant endTime;
    private AssignmentStatus status;
    private String notes;
    private Instant createdAt;
}
