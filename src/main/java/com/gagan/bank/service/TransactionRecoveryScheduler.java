package com.gagan.bank.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionRecoveryScheduler {

    private final TransactionRecoveryService transactionRecoveryService;

    @Value("${bank.transaction-recovery.stale-after-minutes:10}")
    private long staleAfterMinutes;

    @Scheduled(fixedDelayString = "${bank.transaction-recovery.fixed-delay-ms:60000}")
    public void recoverStalePendingTransactions() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(staleAfterMinutes);

        transactionRecoveryService.recoverStalePendingTransactions(cutoff);
    }
}
