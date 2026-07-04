package com.yugo.trip.controller;

import com.yugo.trip.dto.assignment.AssignmentCreateDTO;
import com.yugo.trip.dto.assignment.AssignmentDTO;
import com.yugo.trip.dto.assignment.AssignmentDetailDTO;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.service.OperatorAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/operator-assignments")
@RequiredArgsConstructor
@Validated
@Tag(name = "Operator Assignments", description = "Assign a driver and conductor to a vehicle and route. One assignment covers both roles.")
public class OperatorAssignmentController {

    private final OperatorAssignmentService assignmentService;
    private final OperatorAssignmentRepository assignmentRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER')")
    @Operation(
        summary = "Create assignment",
        description = "Assigns a driver (required) and optional conductor to a vehicle and route for a time window. Validates no overlapping active assignment for the driver.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public AssignmentDTO createAssignment(@Valid @RequestBody AssignmentCreateDTO dto) {
        return mapToDTO(assignmentService.createAssignment(dto));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    @Operation(
        summary = "List assignments",
        description = "Paginated. Filter by driverId, vehicleId, or status. Status auto-transitions: SCHEDULED → ACTIVE → COMPLETED.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public Page<AssignmentDTO> listAssignments(
            @RequestParam(required = false) UUID driverId,
            @RequestParam(required = false) UUID vehicleId,
            @RequestParam(required = false) AssignmentStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return assignmentRepository.findFiltered(driverId, vehicleId, status, pageable).map(this::mapToDTO);
    }

    @GetMapping("/{operatorId}/current")
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER') "
            + "or #operatorId.equals(authentication.principal)")
    @Operation(
        summary = "Get current assignment for driver or conductor",
        description = "Returns the active assignment for the given user ID, including vehicle and route "
                + "detail. A driver/conductor may only read their own; managers and admins may read any.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public AssignmentDetailDTO getCurrentAssignment(@PathVariable UUID operatorId) {
        return assignmentService.getCurrentAssignment(operatorId);
    }

    private AssignmentDTO mapToDTO(OperatorAssignment a) {
        return AssignmentDTO.builder()
                .assignmentId(a.getAssignmentId())
                .driverId(a.getDriverId())
                .conductorId(a.getConductorId())
                .vehicleId(a.getVehicle().getVehicleId())
                .routeId(a.getRouteId())
                .startTime(a.getStartTime())
                .endTime(a.getEndTime())
                .status(a.getStatus())
                .notes(a.getNotes())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
