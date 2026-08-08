package com.yugo.trip.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class BatchSyncRequest {
    @NotNull
    private UUID holdId;
    @NotNull
    private UUID userId;
    /** Conductor's device ID for audit trail */
    @NotNull
    private String conductorDeviceId;
    @NotNull
    @NotEmpty
    @Valid
    private List<OfflineTripRecord> trips;

    /** Org the conductor belongs to — null for independent operators */
    private UUID orgId;
    /** Set when operator is independent (no org) */
    private UUID ownerUserId;

    /** The signed ticket these trips were sold against — verified before settling. */
    private String holdToken;
}
