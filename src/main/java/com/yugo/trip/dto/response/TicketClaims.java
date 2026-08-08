package com.yugo.trip.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/** Verified claims of a passenger ticket (HOLD) token, from yugo-token. */
@Data
public class TicketClaims {
    private UUID userId;
    private UUID holdId;
    private BigDecimal lockedAmount;
    private long issuedAt;
    private long expiresAt;
}
