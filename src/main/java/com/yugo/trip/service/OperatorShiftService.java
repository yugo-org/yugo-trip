package com.yugo.trip.service;

import com.yugo.trip.dto.shift.ShiftCreateDTO;
import com.yugo.trip.dto.shift.ShiftDTO;
import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.entity.enums.OperatorShiftStatus;
import com.yugo.trip.exception.BusinessRuleException;
import com.yugo.trip.exception.ResourceNotFoundException;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.repository.OperatorShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OperatorShiftService {

    private final OperatorShiftRepository shiftRepository;
    private final OperatorAssignmentRepository assignmentRepository;

    public OperatorShift createShift(ShiftCreateDTO dto) {
        if (hasOverlappingShift(dto.getOperatorId(), dto.getStartTime(), dto.getEndTime())) {
            throw new BusinessRuleException("Operator already has a shift during this time");
        }

        OperatorShift shift = OperatorShift.builder()
                .operatorId(dto.getOperatorId())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .status(OperatorShiftStatus.SCHEDULED)
                .build();

        return shiftRepository.save(shift);
    }

    public boolean isOperatorAvailable(UUID operatorId, Instant startTime, Instant endTime) {
        return shiftRepository.existsByOperatorIdAndStatusAndTimeRange(
                operatorId,
                OperatorShiftStatus.SCHEDULED,
                startTime,
                endTime
        );
    }

    private boolean hasOverlappingShift(UUID operatorId, Instant startTime, Instant endTime) {
        return shiftRepository.existsOverlappingShift(
                operatorId,
                startTime,
                endTime
        );
    }

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kathmandu") // Runs EVERY MINUTE
    @Transactional
    @SchedulerLock(name = "AssignmentStatusUpdater")
    public void updateShiftStatuses() {
        // Start shifts that have begun
        shiftRepository.activateStartedShifts(Instant.now());

        // Complete shifts that have ended
        shiftRepository.completeEndedShifts(Instant.now());
    }
    public List<OperatorShift> getShiftsForOperator(UUID operatorId, Instant from, Instant to) {
        if (from != null && to != null) {
            return shiftRepository.findAllByOperatorIdAndStartTimeBetween(operatorId, from, to);
        } else if (from != null) {
            return shiftRepository.findByOperatorIdAndStartTimeAfter(operatorId, from);
        } else if (to != null) {
            return shiftRepository.findByOperatorIdAndEndTimeBefore(operatorId, to);
        }
        return shiftRepository.findByOperatorId(operatorId);
    }

    public OperatorShift getShiftForAssignment(UUID operatorId, Instant assignmentStart, Instant assignmentEnd) {
        // Find shifts that overlap with assignment period
        List<OperatorShift> shifts = shiftRepository.findShiftsForOperatorInTimeRange(
                operatorId,
                assignmentStart,
                assignmentEnd
        );

        // Verify at least one shift is ACTIVE
        return shifts.stream()
                .filter(s -> s.getStatus() == OperatorShiftStatus.IN_PROGRESS)
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(
                        "No active shift found for assignment period. " +
                                "Assignment: " + assignmentStart + " to " + assignmentEnd
                ));
    }
//    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kathmandu")
//    @Transactional
//    public void syncAssignmentAndShiftStatuses() {
//        Instant now = Instant.now();
//
//        // 1. Activate shifts for active assignments
//        assignmentRepository.findActiveAssignments(now).forEach(assignment -> {
//            shiftRepository.activateShiftsForAssignment(
//                    assignment.getOperatorId(),
//                    assignment.getStartTime(),
//                    assignment.getEndTime(),
//                    now
//            );
//        });
//
//        // 2. Complete shifts for ended assignments
//        assignmentRepository.findCompletedAssignments(now).forEach(assignment -> {
//            shiftRepository.completeShiftsForAssignment(
//                    assignment.getOperatorId(),
//                    assignment.getStartTime(),
//                    assignment.getEndTime(),
//                    now
//            );
//        });
//    }


}
