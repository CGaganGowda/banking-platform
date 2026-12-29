package com.gagan.bank.service;

import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionRecoveryServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransactionPersistenceService transactionPersistenceService;

    @InjectMocks
    private TransactionRecoveryService transactionRecoveryService;

    @Test
    void shouldContinueRecoveryWhenOneTransactionHasOptimisticLockingConflict() {

        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(10);

        Transaction conflictingTransaction = Transaction.builder()
                .transactionId(101L)
                .transactionStatus(TransactionStatus.PENDING)
                .build();

        Transaction recoverableTransaction = Transaction.builder()
                .transactionId(102L)
                .transactionStatus(TransactionStatus.PENDING)
                .build();

        when(transactionRepository.findByTransactionStatusAndCreatedAtBefore(
                        TransactionStatus.PENDING, cutoff)).thenReturn(List.of(conflictingTransaction, recoverableTransaction));
        when(transactionPersistenceService.markStalePendingFailed(101L, cutoff)).thenThrow(new ObjectOptimisticLockingFailureException(Transaction.class, 101L));
        when(transactionPersistenceService.markStalePendingFailed(102L, cutoff)).thenReturn(true);

        List<Long> recoveredIds = transactionRecoveryService.recoverStalePendingTransactions(cutoff);

        assertEquals(List.of(102L), recoveredIds);

        verify(transactionPersistenceService).markStalePendingFailed(101L, cutoff);
        verify(transactionPersistenceService).markStalePendingFailed(102L, cutoff);
    }
}
