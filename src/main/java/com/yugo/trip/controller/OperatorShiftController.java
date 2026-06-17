package com.yugo.trip.controller;

import com.yugo.trip.dto.shift.ShiftCreateDTO;
import com.yugo.trip.dto.shift.ShiftDTO;
import com.yugo.trip.entity.OperatorShift;
import com.yugo.trip.service.OperatorShiftService;
import io.swagger.v3.oas.annotations.Hidden;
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

@Hidden
@RestController
@RequestMapping("/api/v1/operator-shifts")
@RequiredArgsConstructor
@Validated
public class OperatorShiftController {

    private final OperatorShiftService shiftService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShiftDTO createShift(@Valid @RequestBody ShiftCreateDTO dto) {
        OperatorShift shift = shiftService.createShift(dto);
        return mapToDTO(shift);
    }


    @GetMapping("/operator/{operatorId}")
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
