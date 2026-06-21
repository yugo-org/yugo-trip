package com.yugo.trip.controller;

import com.yugo.trip.dto.request.BatchSyncRequest;
import com.yugo.trip.dto.response.BatchSyncResponse;
import com.yugo.trip.service.BatchSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/trips")
@RequiredArgsConstructor
@Tag(name = "Batch Sync", description = "Offline trip sync — conductor device uploads captured trips when connectivity restored.")
public class BatchSyncController {

    private final BatchSyncService batchSyncService;

    @PostMapping("/batch")
    @Operation(
        summary = "Batch sync offline trips",
        description = """
            Conductor device calls this after regaining connectivity.
            Each trip record is settled against the passenger's hold in yugo-wallet.
            client_trip_uuid provides idempotency — duplicate submissions are safe.
            Returns per-trip status: SETTLED | OWED | SKIPPED | FAILED.
            """
    )
    public BatchSyncResponse batchSync(@Valid @RequestBody BatchSyncRequest request) {
        return batchSyncService.sync(request);
    }
}
