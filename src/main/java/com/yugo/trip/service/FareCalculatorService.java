package com.yugo.trip.service;

import com.yugo.trip.dto.response.FareCalculationResponse;
import com.yugo.trip.entity.enums.UserType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class FareCalculatorService {

    public FareCalculationResponse calculateFare(UUID routeId, UUID startStopId, UUID endStopId, UserType userType) {
        // Mock calculation
        BigDecimal baseFare = BigDecimal.valueOf(20);
        BigDecimal discount = switch (userType) {
            case STUDENT -> BigDecimal.valueOf(1/2); // 50% discount
            case SENIOR, DISABLED -> BigDecimal.valueOf(1/2);
            default -> BigDecimal.ZERO; // No discount for regular users
        };
        return FareCalculationResponse.builder()
                .baseFare(baseFare)
                .discountAmount(baseFare.multiply(discount))
                .finalFare(baseFare.multiply(BigDecimal.valueOf(1).subtract(discount)))
                .build();
    }
}
