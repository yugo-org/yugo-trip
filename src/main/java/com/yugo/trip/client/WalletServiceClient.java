package com.yugo.trip.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "wallet-service", url = "${external.services.wallet.url}")
@Profile("!dev") // Use the real service in non-dev profiles
public interface WalletServiceClient {
    @PostMapping("/wallets/debit")
    void debitWallet(
            @RequestParam UUID userId,
            @RequestParam UUID walletId,
            @RequestParam BigDecimal amount,
            @RequestParam String referenceId
    );
}