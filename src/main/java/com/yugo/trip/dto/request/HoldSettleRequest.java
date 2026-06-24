package com.yugo.trip.dto.request;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class HoldSettleRequest {
    private UUID holdId;
    private UUID userId;
    private BigDecimal fareNpr;
    private UUID clientTripUuid;
    private UUID orgId;
    private UUID ownerUserId;
}
