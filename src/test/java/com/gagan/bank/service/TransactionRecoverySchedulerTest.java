package com.gagan.bank.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class TransactionRecoverySchedulerTest {

    @Mock
    private TransactionRecoveryService transactionRecoveryService;

    @InjectMocks
    private TransactionRecoveryScheduler transactionRecoveryScheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(transactionRecoveryScheduler, "staleAfterMinutes", 10L);
    }

    @Test
    void shouldInvokeRecoveryUsingTenMinuteCutoff() {
        when(transactionRecoveryService.recoverStalePendingTransactions(any())).thenReturn(List.of(101L));

        LocalDateTime beforeExecution = LocalDateTime.now();

        transactionRecoveryScheduler.recoverStalePendingTransactions();

        LocalDateTime afterExecution = LocalDateTime.now();

        ArgumentCaptor<LocalDateTime> cutoffCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

        verify(transactionRecoveryService).recoverStalePendingTransactions(cutoffCaptor.capture());

        LocalDateTime actualCutoff = cutoffCaptor.getValue();

        assertFalse(actualCutoff.isBefore(beforeExecution.minusMinutes(10)));
        assertTrue(actualCutoff.isBefore(afterExecution.minusMinutes(10))
                || actualCutoff.isEqual(afterExecution.minusMinutes(10)));
    }
}
