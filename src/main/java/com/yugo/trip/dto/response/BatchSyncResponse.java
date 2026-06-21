package com.yugo.trip.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class BatchSyncResponse {
    private int settled;
    private int owed;
    private int skipped;
    private BigDecimal totalFareSettled;
    private BigDecimal totalOwed;
    private List<TripSyncResult> results;

    @Data
    @Builder
    public static class TripSyncResult {
        private UUID clientTripUuid;
        private UUID serverTripId;
        private String status;  // SETTLED | OWED | SKIPPED
        private BigDecimal fareSettled;
        private BigDecimal owedAmount;
        private String message;
    }
}
