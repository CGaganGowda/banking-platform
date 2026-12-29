package com.gagan.bank.persistence;

import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.exception.*;
import com.gagan.bank.mapper.FailureReasonMapper;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.TransactionRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@AllArgsConstructor
@Service
public class TransactionPersistenceServiceImpl implements TransactionPersistenceService {

    private final TransactionRepository transactionRepository;
    private final FailureReasonMapper failureReasonMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public Transaction createPending(Transaction transaction) {
        transaction.setTransactionStatus(TransactionStatus.PENDING);
        transaction.setFailureReason(null);
        transaction.setCompletedAt(null);
        return transactionRepository.save(transaction);
    }

    @Transactional
    @Override
    public Transaction markSuccess(Long transactionId) {

        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(
                () -> new TransactionNotFoundException("Transaction not found with id: "+transactionId)
        );
        TransactionStatus currentStatus = transaction.getTransactionStatus();
        if(currentStatus == TransactionStatus.SUCCESS){
            log.warn("Transaction {} already marked as SUCCESS", transaction.getReferenceNumber());
            return transaction;
        }
        if(currentStatus == TransactionStatus.FAILED){
            throw new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");
        }
        transaction.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction.setCompletedAt(LocalDateTime.now());

        log.info("Transaction {} marked SUCCESS", transaction.getReferenceNumber());
        return transaction;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void markFailed(Long transactionId, RuntimeException exception) {
        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(
                () -> new TransactionNotFoundException("Transaction not found with id: "+transactionId)
        );
        TransactionStatus currentStatus = transaction.getTransactionStatus();
        if(currentStatus == TransactionStatus.SUCCESS){
            throw new IllegalTransactionStateException("Cannot mark SUCCESS transaction as FAILED");
        }
        if(currentStatus == TransactionStatus.FAILED){
            log.warn("Transaction {} already marked as FAILED", transaction.getReferenceNumber());
            return;
        }
        FailureReason failureReason = failureReasonMapper.resolve(exception);

        transaction.setTransactionStatus(TransactionStatus.FAILED);
        transaction.setCompletedAt(LocalDateTime.now());
        transaction.setFailureReason(failureReason);

        log.error("Transaction {} marked FAILED. REASON: {}", transaction.getReferenceNumber(), failureReason);
    }

    @Transactional
    @Override
    public Transaction markCompensationSuccess(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(
                () -> new TransactionNotFoundException("Transaction not found with id: "+transactionId)
        );

        TransactionStatus currentStatus = transaction.getTransactionStatus();

        if(currentStatus == TransactionStatus.SUCCESS){
            log.warn("Compensation Transaction {} already marked as SUCCESS", transaction.getReferenceNumber());
            return transaction;
        }

        if(currentStatus == TransactionStatus.FAILED){
            throw new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");
        }
        transaction.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction.setCompletedAt(LocalDateTime.now());

        log.info("Compensation Transaction {} marked SUCCESS", transaction.getReferenceNumber());
        return transaction;
    }

    @Transactional
    @Override
    public void updateAccountAssociation(Long transactionId, Account sourceAccount, Account destinationAccount) {
        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(
                () -> new TransactionNotFoundException("Transaction not found with id: "+transactionId)
        );
        transaction.setSourceAccount(sourceAccount);
        transaction.setDestinationAccount(destinationAccount);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public boolean markStalePendingFailed(Long transactionId, LocalDateTime cutoff) {
        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(() ->
                new TransactionNotFoundException("Transaction not found with id: " + transactionId));

        if (transaction.getTransactionStatus() != TransactionStatus.PENDING) {
            return false;
        }
        LocalDateTime createdAt = transaction.getCreatedAt();

        if (createdAt == null || !createdAt.isBefore(cutoff)) {
            return false;
        }

        // Balance changes and the SUCCESS status commit atomically in the request transaction, so a PENDING row
        // older than the cutoff can never have moved money, whether or not accounts are linked to it.
        // A request that is somehow still running is protected by the @Version check on this row.
        transaction.setTransactionStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(FailureReason.SYSTEM_ERROR);
        transaction.setCompletedAt(LocalDateTime.now());

        return true;
    }

    /**
     * Fails the row only if it is still PENDING; a no-op for rows that already reached SUCCESS or FAILED.
     * Runs in its own transaction so it can be called from a rolled-back request (see {@link RollbackFailureHandler}).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public boolean markFailedIfPending(Long transactionId, FailureReason failureReason) {
        return transactionRepository.findById(transactionId)
                .filter(transaction -> transaction.getTransactionStatus() == TransactionStatus.PENDING)
                .map(transaction -> {
                    transaction.setTransactionStatus(TransactionStatus.FAILED);
                    transaction.setFailureReason(failureReason);
                    transaction.setCompletedAt(LocalDateTime.now());
                    log.error("Transaction {} marked FAILED because its request transaction was rolled back. REASON: {}",
                            transaction.getReferenceNumber(), failureReason);
                    return true;
                })
                .orElse(false);
    }
}
