package com.yugo.trip.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.yugo.common.dto.wallet.TransactionDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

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
}