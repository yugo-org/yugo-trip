package com.yugo.trip.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FareCalculationResponse {
    private double baseFare;
    private double discountAmount;
    private double finalFare;
}
