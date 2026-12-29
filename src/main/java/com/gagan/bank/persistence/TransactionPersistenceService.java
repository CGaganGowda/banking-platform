package com.gagan.bank.persistence;

import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;

import java.time.LocalDateTime;

public interface TransactionPersistenceService {
    Transaction createPending(Transaction transaction);
    Transaction markSuccess(Long transactionId);
    void markFailed(Long transactionId, RuntimeException exception);
    Transaction markCompensationSuccess(Long transactionId);
    void updateAccountAssociation(Long transactionId, Account sourceAccount, Account destinationAccount);
    boolean markStalePendingFailed(Long transactionId, LocalDateTime cutoff);
    boolean markFailedIfPending(Long transactionId, FailureReason failureReason);
}
