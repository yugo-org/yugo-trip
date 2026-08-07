package com.yugo.trip.service;


import com.yugo.common.dto.trip.vehicle.VehicleTripResponse;
import com.yugo.common.enums.vehicle.VehicleTripStatus;
import com.yugo.common.exception.BadRequestException;
import com.yugo.common.exception.ResourceNotFoundException;
import com.yugo.trip.client.AuthServiceClient;
import com.yugo.trip.dto.request.EndVehicleTripRequest;
import com.yugo.trip.dto.request.StartVehicleTripRequest;
import com.yugo.trip.entity.Vehicle;
import com.yugo.trip.entity.VehicleTrip;
import com.yugo.trip.repository.VehicleTripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehicleTripService {
    private final VehicleTripRepository tripRepository;
    private final VehicleService vehicleService;
    private final AuthServiceClient authServiceClient;
//    private final OperatorService operatorService;

    @Transactional
    public VehicleTripResponse startTrip(StartVehicleTripRequest request) {
        // Validate vehicle and operator exist
        Vehicle vehicle = vehicleService.getVehicleById(request.getVehicleId());
        if (vehicle == null) {
            throw new ResourceNotFoundException(
                    "Vehicle not found with ID: " + request.getVehicleId(), "400"
            );
        }
        // The operator is the authenticated caller (already passed @PreAuthorize); this
        // existence check is best-effort — a flaky internal auth call must not block a run.
        try {
            Boolean exists = authServiceClient.validateUser(request.getOperatorId());
            if (Boolean.FALSE.equals(exists)) {
                throw new ResourceNotFoundException(
                        "Operator not found with ID: " + request.getOperatorId(), "400");
            }
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Operator validation call failed ({}), proceeding — caller is authenticated", e.getMessage());
        }

        // Check for existing active trip
        tripRepository.findByVehicleIdAndStatus(request.getVehicleId(), VehicleTripStatus.IN_PROGRESS)
                .ifPresent(trip -> {
                    throw new IllegalStateException("Vehicle already has an active trip");
                });

        VehicleTrip trip = VehicleTrip.builder()
                .vehicleId(request.getVehicleId())
                .operatorId(request.getOperatorId())
                .conductorId(request.getConductorId())
                .routeId(request.getRouteId())
                .assignmentId(request.getAssignmentId())
                .status(VehicleTripStatus.IN_PROGRESS)
                .actualStart(OffsetDateTime.now())
                .lastUpdated(OffsetDateTime.now())
                .createdAt(OffsetDateTime.now())
                .build();

        trip = tripRepository.save(trip);
        log.info("Started new trip {} for vehicle {}", trip.getId(), trip.getVehicleId());

        return mapToResponse(trip);
    }

    @Transactional
    public VehicleTripResponse endTrip(EndVehicleTripRequest request) {
        VehicleTrip trip = resolveTrip(request);

        trip.setStatus(VehicleTripStatus.COMPLETED);
        trip.setActualEnd(OffsetDateTime.now());
        trip.setLastUpdated(OffsetDateTime.now());
        trip.setNotes(request.getNotes());

        trip = tripRepository.save(trip);
        log.info("Completed trip {} for vehicle {}", trip.getId(), trip.getVehicleId());

        return mapToResponse(trip);
    }

    private VehicleTrip resolveTrip(EndVehicleTripRequest request) {
        if (request.getTripId() != null) {
            return tripRepository.findById(request.getTripId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Trip not found with ID: " + request.getTripId(), "400"

                    ));
        }

        if (request.getVehicleId() != null && request.getOperatorId() != null) {
            return tripRepository.findByVehicleIdAndOperatorIdAndStatus(
                            request.getVehicleId(),
                            request.getOperatorId(),
                            VehicleTripStatus.IN_PROGRESS)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No active trip found for vehicle " + request.getVehicleId() +
                                    " and operator " + request.getOperatorId(), "400"
                    ));
        }

        throw new BadRequestException("Either tripId or vehicleId+operatorId must be provided", "400");
    }

    public VehicleTripResponse mapToResponse(VehicleTrip trip) {
        return VehicleTripResponse.builder()
                .tripId(trip.getId())
                .vehicleId(trip.getVehicleId())
                .driverId(trip.getOperatorId())
                .conductorId(trip.getConductorId())
                .routeId(trip.getRouteId())
                .assignmentId(trip.getAssignmentId())
                .status(trip.getStatus())
                .actualStart(trip.getActualStart())
                .actualEnd(trip.getActualEnd())
                .currentStopId(trip.getCurrentStopId())
                .nextStopId(trip.getNextStopId())
                .notes(trip.getNotes())
                .createdAt(trip.getCreatedAt())
                .lastUpdated(trip.getLastUpdated())
                .build();
    }

    public VehicleTripResponse getActiveTrip(UUID vehicleId) {
        Vehicle vehicle = vehicleService.getVehicleById(vehicleId);
        if (vehicle == null) {
            return null;
        }
        return tripRepository
                .findByVehicleIdAndStatus(vehicle.getVehicleId(), VehicleTripStatus.IN_PROGRESS)
                .map(this::mapToResponse)
                .orElse(null);
    }

    public List<VehicleTripResponse> getAllActiveTrips() {
        List<VehicleTrip> activeTrips = tripRepository.findAllByStatus(VehicleTripStatus.IN_PROGRESS);
        if (activeTrips.isEmpty()) {
            return List.of();
        }
        return activeTrips.stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<VehicleTripResponse> getAllTripsByVehicleId(UUID vehicleId) {
        Vehicle vehicle = vehicleService.getVehicleById(vehicleId);
        if (vehicle == null) {
            throw new ResourceNotFoundException(
                    "Vehicle not found with ID: " + vehicleId, "400"
            );
        }

        List<VehicleTrip> trips = tripRepository.findAllByVehicleId(vehicleId);
        if (trips.isEmpty()) {
            return null;
        }
        return trips.stream()
                .map(this::mapToResponse)
                .toList();

    }

    public List<VehicleTripResponse> getAllTrips() {
        List<VehicleTrip> allTrips = tripRepository.findAll();
        if (allTrips.isEmpty()) {
            return List.of();
        }
        return allTrips.stream()
                .map(this::mapToResponse)
                .toList();
    }
}