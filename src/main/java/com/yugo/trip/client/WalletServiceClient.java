package com.yugo.trip.client;

import com.yugo.common.dto.wallet.WalletDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import com.yugo.common.dto.wallet.TransactionDto;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "yugo-wallet", url = "${external.services.wallet.url}")
public interface WalletServiceClient {
    @PostMapping("/api/wallets/deduct")
    TransactionDto deductFare(
            @RequestHeader("X-User-ID") UUID userId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "reference", required = false) String reference
    );

    @GetMapping("/api/wallets/{userId}")
    WalletDTO getWallet(@PathVariable("userId") UUID userId);
}