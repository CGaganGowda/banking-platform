package com.gagan.bank.service;

import com.gagan.bank.enums.*;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionRecoveryServiceIntegrationTest {

    @Autowired
    private TransactionRecoveryService transactionRecoveryService;
    @Autowired
    private TransactionPersistenceService transactionPersistenceService;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldRecoverStalePendingTransactionAndLeaveRecentOneUnchanged() {
        Transaction stale = transactionPersistenceService.createPending(
                Transaction.builder()
                        .referenceNumber("TXN20261026PEND0007")
                        .transactionType(TransactionType.DEPOSIT)
                        .transactionStatus(TransactionStatus.PENDING)
                        .amount(new BigDecimal("100.00"))
                        .currency(Currency.INR)
                        .channel(Channel.WEB)
                        .initiatedBy(InitiatedBy.ADMIN)
                        .build()
        );

        Transaction recent = transactionPersistenceService.createPending(
                Transaction.builder()
                        .referenceNumber("TXN20261026PEND0008")
                        .transactionType(TransactionType.DEPOSIT)
                        .transactionStatus(TransactionStatus.PENDING)
                        .amount(new BigDecimal("200.00"))
                        .currency(Currency.INR)
                        .channel(Channel.WEB)
                        .initiatedBy(InitiatedBy.ADMIN)
                        .build()
        );

        LocalDateTime staleCreatedAt = LocalDateTime.now().minusMinutes(10);
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(5);

        jdbcTemplate.update("UPDATE transactions SET created_at = ? WHERE transaction_id = ?", Timestamp.valueOf(staleCreatedAt), stale.getTransactionId());

        List<Long> recoveredTransactionIds = transactionRecoveryService.recoverStalePendingTransactions(cutoff);

        Transaction persistedStale = transactionRepository.findById(stale.getTransactionId()).orElseThrow();
        Transaction persistedRecent = transactionRepository.findById(recent.getTransactionId()).orElseThrow();

        assertEquals(List.of(stale.getTransactionId()), recoveredTransactionIds);
        assertEquals(TransactionStatus.FAILED, persistedStale.getTransactionStatus());
        assertEquals(FailureReason.SYSTEM_ERROR, persistedStale.getFailureReason());
        assertNotNull(persistedStale.getCompletedAt());

        assertEquals(TransactionStatus.PENDING, persistedRecent.getTransactionStatus());
        assertNull(persistedRecent.getFailureReason());
        assertNull(persistedRecent.getCompletedAt());
    }
}
