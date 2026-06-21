package com.yugo.trip.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class HoldSettleResponse {
    private UUID holdId;
    private BigDecimal fareSettled;
    private BigDecimal remainingOnHold;
    private boolean owed;
    private BigDecimal owedAmount;
    private String holdStatus;
}
