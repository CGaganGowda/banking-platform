package com.gagan.bank.validation.business;

import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.TransactionValidationContext;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.exception.DuplicateTransactionException;
import com.gagan.bank.exception.IllegalTransactionStateException;
import com.gagan.bank.exception.InvalidTransactionTypeException;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.TransactionRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@AllArgsConstructor
@Component
public class CompensationBusinessValidator {

    private final TransactionRepository transactionRepository;
    private final TransactionBusinessValidator transactionBusinessValidator;
    private final TransactionProperties transactionProperties;

    public TransactionValidationContext validateRefund(Transaction transaction){

        validateOriginalTransaction(transaction);

        if(transaction.getTransactionType() == TransactionType.REFUND){
            throw new InvalidTransactionTypeException("Refund transaction cannot be refunded.");
        }
        validateDuplicateCompensation(transaction, TransactionType.REFUND);
        return switch (transaction.getTransactionType()) {
            case TRANSFER -> validateCompensationTransfer(transaction);
            case WITHDRAWAL -> validateCompensationWithdrawal(transaction);
            case DEPOSIT -> validateCompensationDeposit(transaction);
            default -> throw new InvalidTransactionTypeException("Invalid transaction type");
        };
    }

    public TransactionValidationContext validateReversal(Transaction transaction){
        validateOriginalTransaction(transaction);

        if(transaction.getTransactionType() == TransactionType.REVERSAL){
            throw new InvalidTransactionTypeException("Reversal transaction cannot be processed again.");
        }
        if(transaction.getTransactionType() == TransactionType.REFUND){
            throw new InvalidTransactionTypeException("Refund transaction cannot be reversed.");
        }
        validateDuplicateCompensation(transaction, TransactionType.REVERSAL);

        return switch (transaction.getTransactionType()) {
            case TRANSFER -> validateCompensationTransfer(transaction);
            case WITHDRAWAL -> validateCompensationWithdrawal(transaction);
            case DEPOSIT -> validateCompensationDeposit(transaction);
            default -> throw new InvalidTransactionTypeException("Invalid transaction type");
        };
    }

    private void validateOriginalTransaction(Transaction transaction){
        if(transaction.getTransactionStatus() != TransactionStatus.SUCCESS){
            throw new IllegalTransactionStateException("Invalid Transaction Status");
        }
    }

    private void validateDuplicateCompensation(Transaction transaction, TransactionType transactionType){

        boolean exists = transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, transactionType, TransactionStatus.SUCCESS);

        if (exists) {
            if (transactionType == TransactionType.REFUND) {
                throw new DuplicateTransactionException("Transaction has already been refunded.");
            }
            if (transactionType == TransactionType.REVERSAL) {
                throw new DuplicateTransactionException("Transaction has already been reversed.");
            }
        }

        // A transaction may be compensated at most once, by EITHER a refund or a reversal. This also
        // rejects a request while another compensation for the same transaction is still PENDING.
        boolean alreadyCompensated = transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(
                transaction,
                List.of(TransactionType.REFUND, TransactionType.REVERSAL),
                List.of(TransactionStatus.SUCCESS, TransactionStatus.PENDING));

        if (alreadyCompensated) {
            throw new DuplicateTransactionException("Transaction already has a refund or reversal that is completed or in progress.");
        }
    }

    private TransactionValidationContext validateCompensationTransfer(Transaction transaction){
        Account debitAccount =  transaction.getDestinationAccount();
        Account creditAccount = transaction.getSourceAccount();
        transactionBusinessValidator.validateAccountEligibility(debitAccount);
        transactionBusinessValidator.validateAccountEligibility(creditAccount);
        transactionBusinessValidator.validateSufficientBalance(debitAccount,transaction.getAmount());
        transactionBusinessValidator.validateMinimumBalance(debitAccount, transaction.getAmount(),transactionProperties.getTransferMinBalance(debitAccount.getAccountType()));

        return TransactionValidationContext.builder()
                .originalTransaction(transaction)
                .primaryAccount(debitAccount)
                .secondaryAccount(creditAccount)
                .build();
    }

    private TransactionValidationContext validateCompensationWithdrawal(Transaction transaction){
        Account creditAccount = transaction.getSourceAccount();
        transactionBusinessValidator.validateAccountEligibility(creditAccount);

        return TransactionValidationContext.builder()
                .originalTransaction(transaction)
                .secondaryAccount(creditAccount)
                .build();
    }

    private TransactionValidationContext validateCompensationDeposit(Transaction transaction){
        Account debitAccount = transaction.getDestinationAccount();
        transactionBusinessValidator.validateAccountEligibility(debitAccount);
        transactionBusinessValidator.validateSufficientBalance(debitAccount,transaction.getAmount());
        transactionBusinessValidator.validateMinimumBalance(debitAccount, transaction.getAmount(),transactionProperties.getWithdrawalMinBalance(debitAccount.getAccountType()));

        return TransactionValidationContext.builder()
                .originalTransaction(transaction)
                .primaryAccount(debitAccount)
                .build();
    }
}
