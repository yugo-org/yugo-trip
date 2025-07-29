package com.yugo.trip.dto.assignment;

import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.entity.enums.AssignmentType;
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
    private UUID operatorId;
    private UUID vehicleId;
    private AssignmentType assignmentType;
    private Instant startTime;
    private Instant endTime;
    private AssignmentStatus status;
    private UUID routeId;
    private String notes;
    private Instant createdAt;
}
