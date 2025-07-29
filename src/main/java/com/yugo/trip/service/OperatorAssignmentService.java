package com.yugo.trip.service;

import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.entity.enums.VehicleStatus;
import com.yugo.trip.exception.BusinessRuleException;
import com.yugo.trip.exception.ResourceNotFoundException;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OperatorAssignmentService {

    private final OperatorAssignmentRepository assignmentRepository;
    private final VehicleRepository vehicleRepository;
    private final OperatorShiftService shiftService;

    @Transactional
    public OperatorAssignment createAssignment(AssignmentCreateDTO dto) {
        // Validate vehicle exists and is available
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new BusinessRuleException("Vehicle is not available for assignment");
        }

        // Check operator availability
        if (hasOverlappingAssignment(dto.getOperatorId(), dto.getStartTime(), dto.getEndTime())) {
            throw new BusinessRuleException("Operator already has an assignment during this time");
        }

        // Check if operator has a shift during this time
        if (!shiftService.isOperatorAvailable(dto.getOperatorId(), dto.getStartTime(), dto.getEndTime())) {
            throw new BusinessRuleException("Operator is not scheduled to work during this time");
        }

        OperatorAssignment assignment = OperatorAssignment.builder()
                .operatorId(dto.getOperatorId())
                .vehicle(vehicle)
                .assignmentType(dto.getAssignmentType())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .status(AssignmentStatus.SCHEDULED)
                .routeId(dto.getRouteId())
                .notes(dto.getNotes())
                .build();

        return assignmentRepository.save(assignment);
    }

    private boolean hasOverlappingAssignment(UUID operatorId, Instant startTime, Instant endTime) {
        return assignmentRepository.existsOverlappingAssignment(
                operatorId,
                startTime,
                endTime != null ? endTime : startTime.plus(365, ChronoUnit.DAYS)
        );
    }

    public List<OperatorAssignment> getActiveAssignmentsForVehicle(UUID vehicleId) {
        return assignmentRepository.findActiveAssignmentsForVehicle(vehicleId);
    }

    @Scheduled(cron = "0 * * * * *") // Run every minute
    public void updateAssignmentStatuses() {
        // Activate scheduled assignments that have started
        assignmentRepository.activateScheduledAssignments(Instant.now());

        // Complete active assignments that have ended
        assignmentRepository.completeEndedAssignments(Instant.now());
    }

    public List<OperatorAssignment> getAssignmentsForOperator(UUID operatorId) {
        return assignmentRepository.findByOperatorId(operatorId);
    }

    public List<OperatorAssignment> getActiveAssignmentsForOperator(UUID operatorId) {
        return assignmentRepository.findByOperatorIdAndStatus(
                operatorId,
                AssignmentStatus.ACTIVE
        );
    }
}