package com.yugo.trip.service;

import com.yugo.common.dto.route.RouteResponse;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.trip.client.RouteServiceClient;
import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.dto.assignment.AssignmentDetailDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.exception.BusinessRuleException;
import com.yugo.trip.exception.ResourceNotFoundException;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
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
    private final VehicleService vehicleService;
    private final RouteServiceClient routeClient;

    @Transactional
    public OperatorAssignment createAssignment(AssignmentCreateDTO dto) {
        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new BusinessRuleException("Vehicle is not available for assignment");
        }

        if (hasOverlappingAssignment(dto.getDriverId(), dto.getStartTime(), dto.getEndTime())) {
            throw new BusinessRuleException("Driver already has an assignment during this time");
        }

        OperatorAssignment assignment = OperatorAssignment.builder()
                .driverId(dto.getDriverId())
                .conductorId(dto.getConductorId())
                .vehicle(vehicle)
                .routeId(dto.getRouteId())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                // A shift that has already begun is active now, not in up to a minute when
                // the status job next runs. Waiting on that job means an operator who was
                // just assigned opens the app and is told they are off duty.
                .status(isUnderway(dto.getStartTime(), dto.getEndTime())
                        ? AssignmentStatus.ACTIVE
                        : AssignmentStatus.SCHEDULED)
                .notes(dto.getNotes())
                .build();

        return assignmentRepository.save(assignment);
    }

    /** True when now falls inside the shift window, so the assignment is live on creation. */
    private boolean isUnderway(Instant startTime, Instant endTime) {
        Instant now = Instant.now();
        boolean started = startTime == null || !startTime.isAfter(now);
        boolean notFinished = endTime == null || endTime.isAfter(now);
        return started && notFinished;
    }

    public AssignmentDetailDTO getCurrentAssignment(UUID operatorId) {
        // No active assignment is a normal off-duty state, not an error — return null (200).
        OperatorAssignment assignment = assignmentRepository.findActiveAssignmentForOperator(operatorId)
                .orElse(null);
        if (assignment == null) {
            return null;
        }

        VehicleDTO vehicle = vehicleService.getVehicleDetails(assignment.getVehicle().getVehicleId());
        RouteResponse route = routeClient.getRouteById(assignment.getRouteId());

        return AssignmentDetailDTO.builder()
                .assignmentId(assignment.getAssignmentId())
                .driverId(assignment.getDriverId())
                .conductorId(assignment.getConductorId())
                .vehicle(vehicle)
                .route(route)
                .startTime(assignment.getStartTime())
                .endTime(assignment.getEndTime())
                .notes(assignment.getNotes())
                .build();
    }

    public List<OperatorAssignment> getActiveAssignmentsForVehicle(UUID vehicleId) {
        return assignmentRepository.findActiveAssignmentsForVehicle(vehicleId);
    }

    public List<OperatorAssignment> getAssignmentsForOperator(UUID driverId) {
        return assignmentRepository.findByDriverId(driverId);
    }

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kathmandu")
    @Transactional
    @SchedulerLock(name = "AssignmentStatusUpdater")
    public void updateAssignmentStatuses() {
        Instant now = Instant.now();
        int activated = assignmentRepository.activateScheduledAssignments(now);
        int completed = assignmentRepository.completeEndedAssignments(now);
        log.debug("Assignment status update — activated: {}, completed: {}", activated, completed);
    }

    private boolean hasOverlappingAssignment(UUID driverId, Instant startTime, Instant endTime) {
        return assignmentRepository.existsOverlappingAssignment(
                driverId,
                startTime,
                endTime != null ? endTime : startTime.plus(365, ChronoUnit.DAYS)
        );
    }
}
