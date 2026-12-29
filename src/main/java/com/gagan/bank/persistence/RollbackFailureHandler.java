package com.gagan.bank.persistence;

import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.model.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Guarantees that a PENDING transaction row never outlives a rolled-back request.
 * <p>
 * Most failures happen inside the service's try/catch, which marks the row FAILED. But optimistic-lock
 * conflicts are detected when the request transaction flushes at COMMIT, outside that try/catch, so the row
 * used to stay PENDING until the recovery job found it. Registering this handler right after the pending row
 * is created fails the row as soon as the request transaction has rolled back.
 * <p>
 * It deliberately runs in {@code afterCompletion}: by then the request transaction has released its row
 * locks, so the REQUIRES_NEW update cannot block on them. Flushing earlier and failing the row from inside the
 * request would wait on the request's own locks.
 */
@Slf4j
public final class RollbackFailureHandler {

    private RollbackFailureHandler() {
    }

    public static void register(Transaction pendingTransaction, TransactionPersistenceService persistenceService) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        Long transactionId = pendingTransaction.getTransactionId();
        if (transactionId == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    return;
                }
                try {
                    persistenceService.markFailedIfPending(transactionId, FailureReason.SYSTEM_ERROR);
                } catch (RuntimeException ex) {
                    // The recovery job will still fail the row later.
                    log.error("Could not mark transaction {} as FAILED after rollback", transactionId, ex);
                }
            }
        });
    }
}
