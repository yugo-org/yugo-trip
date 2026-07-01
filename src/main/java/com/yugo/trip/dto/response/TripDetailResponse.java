package com.yugo.trip.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripDetailResponse {
    private UUID tripId;
    private UUID userId;
    private String status;

    private UUID routeId;
    private String routeCode;
    private String routeName;
    private String fareMode;

    private UUID vehicleId;

    private BigDecimal baseFare;
    private BigDecimal discountedFare;
    private String currency;

    private Instant startedAt;
    private Instant completedAt;

    private StopDetail startStop;
    private StopDetail endStop;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StopDetail {
        private UUID id;
        private String name;
        private Double latitude;
        private Double longitude;
    }
}
