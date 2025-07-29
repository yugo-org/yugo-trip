package com.yugo.trip.controller;

import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.dto.assignment.AssignmentDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.service.OperatorAssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/operator-assignments")
@RequiredArgsConstructor
@Validated
public class OperatorAssignmentController {

    private final OperatorAssignmentService assignmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDTO createAssignment(@Valid @RequestBody AssignmentCreateDTO dto) {
        OperatorAssignment assignment = assignmentService.createAssignment(dto);
        return mapToDTO(assignment);
    }

    @GetMapping("/vehicle/{vehicleId}")
    public List<AssignmentDTO> getAssignmentsForVehicle(@PathVariable UUID vehicleId) {
        return assignmentService.getActiveAssignmentsForVehicle(vehicleId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @GetMapping("/operator/{operatorId}")
    public List<AssignmentDTO> getAssignmentsForOperator(@PathVariable UUID operatorId) {
        return assignmentService.getAssignmentsForOperator(operatorId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private AssignmentDTO mapToDTO(OperatorAssignment assignment) {
        return AssignmentDTO.builder()
                .assignmentId(assignment.getAssignmentId())
                .operatorId(assignment.getOperatorId())
                .vehicleId(assignment.getVehicle().getVehicleId())
                .assignmentType(assignment.getAssignmentType())
                .startTime(assignment.getStartTime())
                .endTime(assignment.getEndTime())
                .status(assignment.getStatus())
                .routeId(assignment.getRouteId())
                .notes(assignment.getNotes())
                .createdAt(assignment.getCreatedAt())
                .build();
    }
}