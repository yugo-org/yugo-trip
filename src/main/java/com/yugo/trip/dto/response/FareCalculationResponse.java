package com.yugo.trip.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class FareCalculationResponse {
    private BigDecimal baseFare;
    private BigDecimal discountAmount;
    private BigDecimal finalFare;


}
