package com.yugo.trip.controller;

import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.dto.assignment.AssignmentDTO;
import com.yugo.trip.dto.assignment.AssignmentDetailDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.exception.ResourceNotFoundException;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.service.OperatorAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/operator-assignments")
@RequiredArgsConstructor
@Validated
@Tag(name = "Operator Assignments (Admin)", description = "Assign bus operators to vehicles and routes. ADMIN only.")
public class OperatorAssignmentController {

    private final OperatorAssignmentService assignmentService;
    private final OperatorAssignmentRepository assignmentRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create assignment", description = "Assigns an operator to a vehicle+route for a given time window. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public AssignmentDTO createAssignment(@Valid @RequestBody AssignmentCreateDTO dto) {
        OperatorAssignment assignment = assignmentService.createAssignment(dto);
        return mapToDTO(assignment);
    }

    @GetMapping("/vehicle/{vehicleId}")
    @Operation(summary = "Get assignments for vehicle", security = @SecurityRequirement(name = "bearerAuth"))
    public List<AssignmentDTO> getAssignmentsForVehicle(@PathVariable UUID vehicleId) {
        return assignmentService.getActiveAssignmentsForVehicle(vehicleId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @GetMapping("/{operatorId}/current")
    @Operation(summary = "Get current assignment for operator", security = @SecurityRequirement(name = "bearerAuth"))
    public AssignmentDetailDTO getAssignmentDetails(
            @PathVariable UUID operatorId) {
        return assignmentService.getCurrentAssignment(operatorId);
    }




    @GetMapping("/operator/{operatorId}")
    @Operation(summary = "Get all assignments for operator", security = @SecurityRequirement(name = "bearerAuth"))
    public List<AssignmentDTO> getAssignmentsForOperator(@PathVariable UUID operatorId) {
        return assignmentService.getAssignmentsForOperator(operatorId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

//    @PostMapping("/{id}/force-activate-now")
//    public ResponseEntity<String> forceActivateNow(@PathVariable UUID id) {
//        OperatorAssignment assignment = assignmentRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
//
//        if (assignment.getStatus() != AssignmentStatus.SCHEDULED) {
//            return ResponseEntity.badRequest().body("Assignment is not in SCHEDULED state");
//        }
//
//        assignment.setStatus(AssignmentStatus.ACTIVE);
//        assignmentRepository.save(assignment);
//
//        return ResponseEntity.ok("Assignment " + id + " force-activated at " + Instant.now());
//    }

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