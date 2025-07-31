package com.yugo.trip.service;

import com.yugo.common.dto.route.RouteWithStopsResponse;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.trip.client.RouteServiceClient;
import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.dto.assignment.AssignmentDetailDTO;
import com.yugo.trip.dto.shift.ShiftDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.repository.OperatorShiftRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.entity.enums.OperatorShiftStatus;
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
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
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
    private final OperatorShiftRepository shiftRepository;
    private final VehicleService vehicleService;
    private final RouteServiceClient routeClient;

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

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kathmandu") // Runs EVERY MINUTE
    @Transactional
    @SchedulerLock(name = "AssignmentStatusUpdater")
    public void updateAssignmentStatuses() {
        Instant now = Instant.now();
        ZonedDateTime nptNow = ZonedDateTime.now(ZoneId.of("Asia/Kathmandu"));

        log.info("Checking assignments at UTC: {} | NPT: {}", now, nptNow);

        // 1. Activate scheduled assignments that should be active now
        int activated = assignmentRepository.activateScheduledAssignments(now);

        // 2. Complete assignments that have ended
        int completed = assignmentRepository.completeEndedAssignments(now);

        log.info("Results - Activated: {}, Completed: {}", activated, completed);

        // 3. Debug any assignments that should have activated
        if (activated == 0) {
            log.debug("No assignments activated. Checking pending...");
            List<OperatorAssignment> pending = assignmentRepository
                    .findAllByStatusAndStartTimeBeforeAndEndTimeAfter(
                            AssignmentStatus.SCHEDULED,
                            now.minusSeconds(60), // Check last minute window
                            now
                    );
            log.debug("Pending assignments: {}", pending);
        }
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

    public AssignmentDetailDTO getCurrentAssignment(UUID operatorId) {
        // 1. Get current date in NPT
        ZonedDateTime nowNPT = ZonedDateTime.now(ZoneId.of("Asia/Kathmandu"));
        LocalDate today = nowNPT.toLocalDate();
        Instant dayStart = today.atStartOfDay(ZoneId.of("Asia/Kathmandu")).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(ZoneId.of("Asia/Kathmandu")).toInstant();

        // 2. Get active assignment
        OperatorAssignment assignment = assignmentRepository.findActiveAssignmentForOperator(operatorId)
                .orElseThrow(() -> new ResourceNotFoundException("No active assignment found for operator"));

        // 3. Get TODAY'S shift (filter by current date)
        OperatorShift shift = shiftRepository.findByOperatorIdAndStartTimeBetween(
                operatorId,
                dayStart,
                dayEnd
        ).orElseThrow(
                () -> new ResourceNotFoundException("No shift found for operator on " + today)
        );

        if (shift == null) {
            throw new ResourceNotFoundException("No shift found for operator on " + today);
        }

        // 4. Auto-update shift status if needed
        if (shift.getStatus() == OperatorShiftStatus.SCHEDULED &&
                nowNPT.toInstant().isAfter(shift.getStartTime())) {
            shift.setStatus(OperatorShiftStatus.IN_PROGRESS);
            shiftRepository.save(shift);
        }

        // 5. Get vehicle and route details
        VehicleDTO vehicle = vehicleService.getVehicleDetails(assignment.getVehicle().getVehicleId());
        RouteWithStopsResponse route = routeClient.getRouteStopsByRouteId(assignment.getRouteId());

        return AssignmentDetailDTO.builder()
                .assignmentId(assignment.getAssignmentId())
                .vehicle(vehicle)
                .route(route)
                .shift(mapToShiftDTO(shift))
                .notes(assignment.getNotes())
                .build();
    }

    private ShiftDTO mapToShiftDTO(OperatorShift shift) {
        return ShiftDTO.builder()
                .shiftId(shift.getShiftId())
                .operatorId(shift.getOperatorId())
                .startTime(shift.getStartTime())
                .endTime(shift.getEndTime())
                .status(mapToShiftStatus(shift.getStatus()))
                .createdAt(shift.getCreatedAt())
                .build();
    }

    private OperatorShiftStatus mapToShiftStatus(OperatorShiftStatus status) {
        if (status == null) {
            return OperatorShiftStatus.SCHEDULED; // Default status if null
        }
        switch (status) {
            case SCHEDULED:
                return OperatorShiftStatus.SCHEDULED;
            case IN_PROGRESS:
                return OperatorShiftStatus.IN_PROGRESS;
            case COMPLETED:
                return OperatorShiftStatus.COMPLETED;

            default:
                throw new IllegalArgumentException("Unknown shift status: " + status);
        }
    }
}