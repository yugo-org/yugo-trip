package com.yugo.trip.dto.shift;

import com.yugo.trip.entity.enums.OperatorShiftStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftDTO {
    private UUID shiftId;
    private UUID operatorId;
    private Instant startTime;
    private Instant endTime;
    private OperatorShiftStatus status;
    private Instant createdAt;
}
