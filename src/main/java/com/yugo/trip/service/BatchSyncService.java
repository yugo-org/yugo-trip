package com.yugo.trip.service;

import com.yugo.common.enums.TripStatus;
import com.yugo.trip.client.WalletServiceClient;
import com.yugo.trip.dto.request.BatchSyncRequest;
import com.yugo.trip.dto.request.HoldSettleRequest;
import com.yugo.trip.dto.request.OfflineTripRecord;
import com.yugo.trip.dto.response.BatchSyncResponse;
import com.yugo.trip.dto.response.HoldSettleResponse;
import com.yugo.trip.entity.Trip;
import com.yugo.trip.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class BatchSyncService {

    private final TripRepository tripRepo;
    private final WalletServiceClient walletClient;
    private final TripService tripService;

    @Transactional
    public BatchSyncResponse sync(BatchSyncRequest request) {
        List<BatchSyncResponse.TripSyncResult> results = new ArrayList<>();
        int settled = 0, owed = 0, skipped = 0;
        BigDecimal totalSettled = BigDecimal.ZERO;
        BigDecimal totalOwed = BigDecimal.ZERO;

        // The batch is only as trustworthy as the ticket it claims to draw from: verify
        // the signed ticket and make the client-supplied hold/user match its claims.
        // Without this an offline device could invent a holdId and settle against it.
        if (request.getHoldToken() != null && !request.getHoldToken().isBlank()) {
            com.yugo.trip.dto.response.TicketClaims claims =
                    tripService.verifyTicket(request.getHoldToken());
            if (claims == null
                    || !claims.getHoldId().equals(request.getHoldId())
                    || !claims.getUserId().equals(request.getUserId())) {
                throw new com.yugo.trip.exception.InvalidTapException(
                        "Ticket does not match the trips being synced");
            }
        } else {
            throw new com.yugo.trip.exception.InvalidTapException(
                    "Offline trips must carry the signed ticket they were sold against");
        }

        for (OfflineTripRecord record : request.getTrips()) {
            // Idempotency check — already synced
            if (tripRepo.existsByClientTripUuid(record.getClientTripUuid())) {
                results.add(BatchSyncResponse.TripSyncResult.builder()
                        .clientTripUuid(record.getClientTripUuid())
                        .status("SKIPPED")
                        .message("Already synced")
                        .fareSettled(BigDecimal.ZERO)
                        .owedAmount(BigDecimal.ZERO)
                        .build());
                skipped++;
                continue;
            }

            try {
                // Settle fare against hold in yugo-wallet
                HoldSettleResponse settle = walletClient.settleHold(
                        HoldSettleRequest.builder()
                                .holdId(request.getHoldId())
                                .userId(record.getUserId())
                                .fareNpr(record.getFareNpr())
                                .clientTripUuid(record.getClientTripUuid())
                                .orgId(request.getOrgId())
                                .ownerUserId(request.getOwnerUserId())
                                .build());

                BigDecimal owedAmount = settle.isOwed()
                        ? (settle.getOwedAmount() != null ? settle.getOwedAmount() : BigDecimal.ZERO)
                        : BigDecimal.ZERO;

                Trip trip = Trip.builder()
                        .userId(record.getUserId())
                        .routeId(record.getRouteId())
                        .startStopId(record.getBoardStopId())
                        .endStopId(record.getAlightStopId())
                        .baseFare(record.getFareNpr())
                        .discountedFare(settle.getFareSettled())
                        .currency("NPR")
                        .status(settle.isOwed() ? TripStatus.COMPLETED : TripStatus.COMPLETED)
                        .startedAt(record.getBoardedAt())
                        .completedAt(Instant.now())
                        .holdId(request.getHoldId())
                        .clientTripUuid(record.getClientTripUuid())
                        .owedAmount(owedAmount)
                        .build();

                trip = tripRepo.save(trip);

                String status = settle.isOwed() ? "OWED" : "SETTLED";
                if (settle.isOwed()) owed++;
                else settled++;

                totalSettled = totalSettled.add(settle.getFareSettled());
                totalOwed = totalOwed.add(owedAmount);

                results.add(BatchSyncResponse.TripSyncResult.builder()
                        .clientTripUuid(record.getClientTripUuid())
                        .serverTripId(trip.getId())
                        .status(status)
                        .fareSettled(settle.getFareSettled())
                        .owedAmount(owedAmount)
                        .build());

            } catch (Exception e) {
                log.error("Failed to sync trip {}: {}", record.getClientTripUuid(), e.getMessage());
                results.add(BatchSyncResponse.TripSyncResult.builder()
                        .clientTripUuid(record.getClientTripUuid())
                        .status("FAILED")
                        .message(e.getMessage())
                        .fareSettled(BigDecimal.ZERO)
                        .owedAmount(BigDecimal.ZERO)
                        .build());
            }
        }

        log.info("Batch sync complete — hold={} settled={} owed={} skipped={}",
                request.getHoldId(), settled, owed, skipped);

        return BatchSyncResponse.builder()
                .settled(settled)
                .owed(owed)
                .skipped(skipped)
                .totalFareSettled(totalSettled)
                .totalOwed(totalOwed)
                .results(results)
                .build();
    }
}
