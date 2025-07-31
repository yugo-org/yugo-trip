package com.yugo.trip.service;

import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.entity.enums.OperatorShiftStatus;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.repository.OperatorShiftRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import jakarta.annotation.PostConstruct;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShiftSchedulerService {
    private final OperatorShiftRepository shiftRepository;
    private final OperatorAssignmentRepository assignmentRepository;

    // Runs at startup and daily at 12:00 AM NPT
    @PostConstruct
    @Scheduled(cron = "0 15 18 * * *", zone = "UTC") // 12:00 AM NPT
    @Transactional
    public void generateDailyShifts() {
        ZonedDateTime nowNPT = ZonedDateTime.now(ZoneId.of("Asia/Kathmandu"));
        LocalDate today = nowNPT.toLocalDate();

        // Calculate start and end of day in NPT
        ZonedDateTime startOfDayNPT = today.atStartOfDay(ZoneId.of("Asia/Kathmandu"));
        ZonedDateTime endOfDayNPT = today.plusDays(1).atStartOfDay(ZoneId.of("Asia/Kathmandu"));
        Instant startOfDay = startOfDayNPT.toInstant();
        Instant endOfDay = endOfDayNPT.toInstant();

        // Skip if shifts already generated
        if (shiftRepository.existsByStartTimeBetween(startOfDay, endOfDay)) {
            log.info("Shifts already generated for {}", today);
            return;
        }

        assignmentRepository.findActiveAssignments().forEach(assignment -> {
            OperatorShift shift = OperatorShift.builder()
                    .operatorId(assignment.getOperatorId())
                    .startTime(today.atTime(6, 0).atZone(ZoneId.of("Asia/Kathmandu")).toInstant())
                    .endTime(today.atTime(14, 0).atZone(ZoneId.of("Asia/Kathmandu")).toInstant())
                    .status(OperatorShiftStatus.SCHEDULED)
                    .build();

            shiftRepository.save(shift);
        });
    }
}