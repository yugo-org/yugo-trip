package com.yugo.trip.service;

import com.yugo.trip.dto.response.FareCalculationResponse;
import com.yugo.trip.entity.enums.UserType;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class FareCalculatorService {

    public FareCalculationResponse calculateFare(UUID routeId, UUID startStopId, UUID endStopId, UserType userType) {
        // Mock calculation
        double baseFare = 20.0;
        double discount = switch (userType) {
            case STUDENT -> 0.5;
            case SENIOR, DISABLED -> 0.4;
            default -> 0;
        };
        return FareCalculationResponse.builder()
                .baseFare(baseFare)
                .discountAmount(baseFare * discount)
                .finalFare(baseFare * (1 - discount))
                .build();
    }
}
