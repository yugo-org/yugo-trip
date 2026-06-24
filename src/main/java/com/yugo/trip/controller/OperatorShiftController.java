package com.yugo.trip.controller;

import com.yugo.trip.dto.shift.ShiftCreateDTO;
import com.yugo.trip.dto.shift.ShiftDTO;
import com.yugo.trip.dto.shift.ShiftSummaryDTO;
import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.service.OperatorShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.PastOrPresent;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/operator-shifts")
@RequiredArgsConstructor
@Validated
@Tag(name = "Operator Shifts (Admin)", description = "Manage bus operator working shifts. ADMIN only.")
public class OperatorShiftController {

    private final OperatorShiftService shiftService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create operator shift", description = "Schedules a work shift for a bus operator. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public ShiftDTO createShift(@Valid @RequestBody ShiftCreateDTO dto) {
        OperatorShift shift = shiftService.createShift(dto);
        return mapToDTO(shift);
    }


    @GetMapping("/{shiftId}/summary")
    @Operation(summary = "Get shift summary",
               description = "Returns trip count, fares collected and passengers served during a shift. ADMIN only.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ShiftSummaryDTO getShiftSummary(@PathVariable UUID shiftId) {
        return shiftService.getShiftSummary(shiftId);
    }

    @GetMapping("/operator/{operatorId}")
    @Operation(summary = "Get shifts for operator", description = "Returns shifts for a given operator, optionally filtered by date range. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public List<ShiftDTO> getShiftsForOperator(
            @PathVariable UUID operatorId,
            @RequestParam(required = false) @PastOrPresent Instant from,
            @RequestParam(required = false) @FutureOrPresent Instant to) {

        List<OperatorShift> shifts = shiftService.getShiftsForOperator(operatorId, from, to);
        return shifts.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private ShiftDTO mapToDTO(OperatorShift shift) {
        return ShiftDTO.builder()
                .shiftId(shift.getShiftId())
                .operatorId(shift.getOperatorId())
                .startTime(shift.getStartTime())
                .endTime(shift.getEndTime())
                .status(shift.getStatus())
                .createdAt(shift.getCreatedAt())
                .build();
    }
}
