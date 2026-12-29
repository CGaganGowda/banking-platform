package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import com.gagan.bank.factory.TransactionFactory;
import com.gagan.bank.model.Account;
import com.gagan.bank.persistence.RollbackFailureHandler;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.validation.business.TransactionBusinessValidator;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@AllArgsConstructor
@Service
public class TransactionServiceImpl implements TransactionService {

    private final TechnicalValidationService technicalValidationService;
    private final TransactionFactory transactionFactory;
    private final TransactionPersistenceService transactionPersistenceService;
    private final TransactionBusinessValidator transactionBusinessValidator;
    private final AccountService accountService;
    private final ModelMapper modelMapper;

    @Transactional
    @Override
    public TransactionResponseDto deposit(DepositRequestDto depositRequestDto, Authentication authentication) {

        technicalValidationService.validateDeposit(depositRequestDto);
        Account account = transactionBusinessValidator.authorizeAccountAccess(
                depositRequestDto.getAccountNumber(), authentication.getName(), "deposit into this account");

        Transaction transaction = transactionFactory.createDepositTransaction(depositRequestDto);
        attachAccounts(transaction, null, account);

        transaction = transactionPersistenceService.createPending(transaction);
        RollbackFailureHandler.register(transaction, transactionPersistenceService);

        try {
            TransactionValidationContext context = transactionBusinessValidator.validateDeposit(depositRequestDto);
            transactionPersistenceService.updateAccountAssociation(transaction.getTransactionId(), null, context.getSecondaryAccount());
            accountService.deposit(context.getSecondaryAccount(), depositRequestDto.getAmount());
            Transaction success = transactionPersistenceService.markSuccess(transaction.getTransactionId());
            return modelMapper.map(success, TransactionResponseDto.class);
        }
        catch (RuntimeException e) {
            transactionPersistenceService.markFailed(transaction.getTransactionId(),e);
            throw e;
        }
    }

    @Transactional
    @Override
    public TransactionResponseDto withdrawal(WithdrawalRequestDto withdrawalRequestDto, Authentication authentication) {
        technicalValidationService.validateWithdrawal(withdrawalRequestDto);
        Account account = transactionBusinessValidator.authorizeAccountAccess(
                withdrawalRequestDto.getAccountNumber(), authentication.getName(), "withdraw from this account");

        Transaction transaction = transactionFactory.createWithdrawalTransaction(withdrawalRequestDto);
        attachAccounts(transaction, account, null);
        transaction = transactionPersistenceService.createPending(transaction);
        RollbackFailureHandler.register(transaction, transactionPersistenceService);

        try {
            TransactionValidationContext context = transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto);
            transactionPersistenceService.updateAccountAssociation(transaction.getTransactionId(),context.getPrimaryAccount(), null);
            accountService.withdrawal(context.getPrimaryAccount(), withdrawalRequestDto.getAmount());
            Transaction success = transactionPersistenceService.markSuccess(transaction.getTransactionId());
            return modelMapper.map(success, TransactionResponseDto.class);
        }
        catch (RuntimeException e) {
            transactionPersistenceService.markFailed(transaction.getTransactionId(),e);
            throw e;
        }
    }

    @Transactional
    @Override
    public TransactionResponseDto transfer(TransferRequestDto transferRequestDto, Authentication authentication) {

        technicalValidationService.validateTransfer(transferRequestDto);
        Account source = transactionBusinessValidator.authorizeAccountAccess(
                transferRequestDto.getSourceAccountNo(), authentication.getName(), "transfer from this account");

        Transaction transaction = transactionFactory.createTransferTransaction(transferRequestDto);
        attachAccounts(transaction, source, null);
        transaction = transactionPersistenceService.createPending(transaction);
        RollbackFailureHandler.register(transaction, transactionPersistenceService);

        try {
            TransactionValidationContext context = transactionBusinessValidator.validateTransfer(transferRequestDto);
            transactionPersistenceService.updateAccountAssociation(transaction.getTransactionId(), context.getPrimaryAccount(), context.getSecondaryAccount());
            accountService.transfer(context.getPrimaryAccount(),context.getSecondaryAccount(),transferRequestDto.getAmount());
            Transaction success = transactionPersistenceService.markSuccess(transaction.getTransactionId());
            return modelMapper.map(success, TransactionResponseDto.class);
        }
        catch (RuntimeException e) {
            transactionPersistenceService.markFailed(transaction.getTransactionId(),e);
            throw e;
        }
    }

    /**
     * Links the already-authorized account(s) to the PENDING row up front, so a transaction that later
     * fails still records which account it was attempted on (customers can see it, and it is auditable).
     * The transaction takes the currency of the account it operates on.
     */
    private void attachAccounts(Transaction transaction, Account source, Account destination) {
        transaction.setSourceAccount(source);
        transaction.setDestinationAccount(destination);
        Account reference = source != null ? source : destination;
        if (reference != null && reference.getCurrency() != null) {
            transaction.setCurrency(reference.getCurrency());
        }
    }

}
