package com.yugo.trip.dto.shift;

import com.yugo.trip.entity.enums.OperatorShiftStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class ShiftSummaryDTO {
    private UUID shiftId;
    private UUID operatorId;
    private Instant startTime;
    private Instant endTime;
    private OperatorShiftStatus status;

    private List<UUID> vehicleIds;

    private int tripCount;
    private int passengersServed;
    private BigDecimal totalBaseFare;
    private BigDecimal totalFareCollected;
    private BigDecimal totalDiscount;
}
