package com.gagan.bank.service;

import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionRecoveryService {

    private final TransactionRepository transactionRepository;
    private final TransactionPersistenceService transactionPersistenceService;

    @Transactional(readOnly = true)
    public List<Long> recoverStalePendingTransactions(LocalDateTime cutoff) {

        List<Transaction> staleTransactions = transactionRepository
                .findByTransactionStatusAndCreatedAtBefore(TransactionStatus.PENDING, cutoff);

        List<Long> recoveredTransactionIds = new ArrayList<>();

        for (Transaction transaction : staleTransactions) {
            Long transactionId = transaction.getTransactionId();

            try {
                boolean recovered = transactionPersistenceService.markStalePendingFailed(transactionId, cutoff);

                if (recovered) {
                    recoveredTransactionIds.add(transactionId);
                }
            } catch (OptimisticLockingFailureException exception) {
                log.warn("Optimistic locking conflict while recovering transaction {}. " + "Skipping this transaction and continuing recovery.",transactionId);
            }
        }
        if (!recoveredTransactionIds.isEmpty()) {
            log.warn("Recovery job marked {} stale transactions as FAILED. Transaction IDs: {}", recoveredTransactionIds.size(), recoveredTransactionIds);
        }
        return recoveredTransactionIds;
    }
}
