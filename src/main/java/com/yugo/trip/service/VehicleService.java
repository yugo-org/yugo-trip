package com.yugo.trip.service;


import com.yugo.common.dto.trip.vehicle.VehicleCreateDTO;
import com.yugo.common.dto.trip.vehicle.VehicleDTO;
import com.yugo.common.enums.vehicle.VehicleStatus;
import com.yugo.trip.entity.OperatorAssignment;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.entity.enums.AssignmentStatus;
import com.yugo.trip.exception.DuplicateResourceException;
import com.yugo.trip.exception.ResourceNotFoundException;
import com.yugo.trip.repository.OperatorAssignmentRepository;
import com.yugo.trip.repository.VehicleRepository;
import com.yugo.trip.util.VehicleFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final OperatorAssignmentRepository assignmentRepository;

    public Vehicle createVehicle(VehicleCreateDTO dto, UUID callerOrgId, UUID callerUserId, String callerRole) {
        if (vehicleRepository.existsByRegistrationNumber(dto.getRegistrationNumber())) {
            throw new DuplicateResourceException("Vehicle with this registration number already exists");
        }

        UUID orgId = null;
        UUID ownerUserId = null;

        if ("ADMIN".equals(callerRole)) {
            // Admin can explicitly set org or leave null (then no owner set — admin-owned)
            orgId = dto.getOrgId();
            if (orgId == null) ownerUserId = null; // admin vehicle, no owner tracking needed
        } else if (callerOrgId != null) {
            // Org-affiliated caller: vehicle belongs to their org
            orgId = callerOrgId;
        } else {
            // Independent operator: vehicle belongs to themselves
            ownerUserId = callerUserId;
        }

        Vehicle vehicle = Vehicle.builder()
                .registrationNumber(dto.getRegistrationNumber())
                .vehicleType(dto.getVehicleType())
                .make(dto.getMake())
                .model(dto.getModel())
                .year(dto.getYear())
                .capacity(dto.getCapacity())
                .fuelType(dto.getFuelType())
                .status(VehicleStatus.AVAILABLE)
                .orgId(orgId)
                .ownerUserId(ownerUserId)
                .build();

        return vehicleRepository.save(vehicle);
    }

    public List<Vehicle> getVehiclesByOrg(UUID orgId) {
        return vehicleRepository.findByOrgId(orgId);
    }

    public List<Vehicle> getVehiclesByOwner(UUID ownerUserId) {
        return vehicleRepository.findByOwnerUserId(ownerUserId);
    }

    public Vehicle updateVehicleStatus(UUID vehicleId, VehicleStatus status) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));

        if (status == VehicleStatus.IN_MAINTENANCE) {
            // Cancel any active assignments
            cancelActiveAssignmentsForVehicle(vehicleId);
        }

        vehicle.setStatus(status);
        return vehicleRepository.save(vehicle);
    }

    private void cancelActiveAssignmentsForVehicle(UUID vehicleId) {
        List<OperatorAssignment> activeAssignments = assignmentRepository.findActiveAssignmentsForVehicle(vehicleId);
        activeAssignments.forEach(assignment -> {
            assignment.setStatus(AssignmentStatus.CANCELLED);
            assignment.setEndTime(Instant.now());
        });
        assignmentRepository.saveAll(activeAssignments);
    }

    public Page<Vehicle> getAllVehicles(Pageable pageable, VehicleFilter filter) {
        return vehicleRepository.findAll((root, query, cb) -> {
            query.distinct(true);

            if (filter.getStatus() != null && filter.getVehicleType() != null) {
                return cb.and(
                        cb.equal(root.get("status"), filter.getStatus()),
                        cb.equal(root.get("vehicleType"), filter.getVehicleType())
                );
            } else if (filter.getStatus() != null) {
                return cb.equal(root.get("status"), filter.getStatus());
            } else if (filter.getVehicleType() != null) {
                return cb.equal(root.get("vehicleType"), filter.getVehicleType());
            }
            return null; // No filtering when both are null
        }, pageable);
    }

    public VehicleDTO getVehicleDetails(UUID vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + vehicleId));

        return mapToVehicleDTO(vehicle);
    }

    private VehicleDTO mapToVehicleDTO(Vehicle vehicle) {
        return VehicleDTO.builder()
                .vehicleId(vehicle.getVehicleId())
                .registrationNumber(vehicle.getRegistrationNumber())
                .vehicleType(vehicle.getVehicleType())
                .fuelType(vehicle.getFuelType())
                .model(vehicle.getModel())
                .createdAt(vehicle.getCreatedAt())
                .capacity(vehicle.getCapacity())
                .status(vehicle.getStatus())
                .build();
    }

    public Vehicle getVehicleById(UUID vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + vehicleId));
    }

    public void deleteVehicle(UUID id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with ID: " + id));

        // Check if the vehicle has any active assignments
        List<OperatorAssignment> activeAssignments = assignmentRepository.findActiveAssignmentsForVehicle(id);
        if (!activeAssignments.isEmpty()) {
            throw new IllegalStateException("Cannot delete vehicle with active assignments");
        }

        vehicleRepository.delete(vehicle);
        log.info("Vehicle with ID {} deleted successfully", id);
    }
}