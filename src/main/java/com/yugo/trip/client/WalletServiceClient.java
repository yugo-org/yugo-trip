package com.yugo.trip.client;

import com.yugo.common.dto.wallet.WalletDTO;
import com.yugo.trip.dto.request.HoldSettleRequest;
import com.yugo.trip.dto.response.HoldSettleResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import com.yugo.common.dto.wallet.TransactionDto;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "yugo-wallet", url = "${external.services.wallet.url}")
public interface WalletServiceClient {
    @PostMapping("/api/v1/wallets/deduct")
    TransactionDto deductFare(
            @RequestHeader("X-User-ID") UUID userId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "reference", required = false) String reference,
            // Trip id: a retried tap-out returns the original charge instead of double-billing.
            @RequestParam(value = "idempotencyKey", required = false) UUID idempotencyKey
    );

    @GetMapping("/api/v1/wallets/{userId}")
    WalletDTO getWallet(@PathVariable("userId") UUID userId);

    /** Record the fare split (passenger debit + operator credit + platform commission). */
    @PostMapping("/api/v1/ledger/record-fare")
    void recordFare(
            @RequestParam("userId") UUID userId,
            @RequestParam(value = "orgId", required = false) UUID orgId,
            @RequestParam(value = "ownerUserId", required = false) UUID ownerUserId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "tripId", required = false) UUID tripId
    );

    @PostMapping("/api/v1/wallet/holds/settle")
    HoldSettleResponse settleHold(@RequestBody HoldSettleRequest request);
}