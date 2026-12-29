package com.gagan.bank.validation.business;

import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.*;
import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.exception.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.repository.AccountRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Objects;

@AllArgsConstructor
@Component
public class TransactionBusinessValidator {

    private final AccountRepository accountRepository;
    private final TransactionProperties transactionProperties;

    /**
     * Ownership check that must run BEFORE any business validation, so that a caller who does not own the
     * account never learns anything about it (status, balance headroom, limits) from validation errors.
     *
     * @return the account when it exists and is owned by {@code username}; {@code null} when no such account exists
     *         (the regular business validation then reports ACCOUNT_NOT_FOUND and the attempt is audited)
     * @throws AccessDeniedException when the account exists but belongs to someone else
     */
    public Account authorizeAccountAccess(String accountNumber, String username, String action) {
        return accountRepository.findByAccountNumber(accountNumber)
                .map(account -> {
                    String ownerUsername = account.getCustomer().getUser().getUsername();
                    if (!Objects.equals(ownerUsername, username)) {
                        throw new AccessDeniedException("You are not authorized to " + action);
                    }
                    return account;
                })
                .orElse(null);
    }

    public TransactionValidationContext validateDeposit(DepositRequestDto depositRequestDto){

        Account account = getAccount(depositRequestDto.getAccountNumber());
        validateAccountEligibility(account);
        validateDepositLimits(account,depositRequestDto.getAmount());

        return TransactionValidationContext.builder()
                .secondaryAccount(account)
                .build();
    }

    public TransactionValidationContext validateWithdrawal(WithdrawalRequestDto withdrawalRequestDto){

        Account account = getAccount(withdrawalRequestDto.getAccountNumber());
        validateAccountEligibility(account);
        validateSufficientBalance(account, withdrawalRequestDto.getAmount());
        validateMinimumBalance(account, withdrawalRequestDto.getAmount(),transactionProperties.getWithdrawalMinBalance(account.getAccountType()));

        return TransactionValidationContext.builder()
                .primaryAccount(account)
                .build();
    }

    public TransactionValidationContext validateTransfer(TransferRequestDto transferRequestDto){
        Account source = getAccount(transferRequestDto.getSourceAccountNo());
        Account destination = getAccount(transferRequestDto.getDestinationAccountNo());

        validateAccountEligibility(source);
        validateAccountEligibility(destination);
        validateSameCurrency(source, destination);

        validateSufficientBalance(source, transferRequestDto.getAmount());
        validateMinimumBalance(source, transferRequestDto.getAmount(), transactionProperties.getTransferMinBalance(source.getAccountType()));

        return TransactionValidationContext.builder()
                .primaryAccount(source)
                .secondaryAccount(destination)
                .build();
    }


    private Account getAccount(String accountNumber){
        return accountRepository.findByAccountNumber(accountNumber).orElseThrow(
                () -> new AccountNotFoundException("Account not found with account no: "+accountNumber)
        );
    }

    private void validateSameCurrency(Account source, Account destination) {
        if (!Objects.equals(source.getCurrency(), destination.getCurrency())) {
            throw new InvalidRequestException("Transfers between accounts with different currencies are not supported");
        }
    }

    public void validateAccountEligibility(Account account){
        if(account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException(String.format(
                    "Transactions are allowed only for ACTIVE accounts. Current status: %s",
                    account.getAccountStatus()
            ));
        }
    }

    private void validateDepositLimits(Account account,BigDecimal amount){
        final BigDecimal limit = transactionProperties.getLimit(account.getAccountType());

        if (amount.compareTo(limit) > 0) {
            throw new InvalidTransactionAmountException(String.format("Maximum deposit amount per transaction for %s account is %s",
                    account.getAccountType(), limit));
        }
    }

    public void validateSufficientBalance(Account account, BigDecimal amount){
        BigDecimal balance = account.getBalance();
        BigDecimal remainingBalance = balance.subtract(amount);
        if(remainingBalance.compareTo(BigDecimal.ZERO) < 0){
            throw new InsufficientBalanceException("Insufficient Funds");
        }
    }

    public void validateMinimumBalance(Account account, BigDecimal amount, BigDecimal minimumBalance) {
        BigDecimal balance = account.getBalance();
        BigDecimal remainingBalance = balance.subtract(amount);
        if (remainingBalance.compareTo(minimumBalance) < 0) {
            throw new MinimumBalanceException("Maintain minimum balance");
        }
    }

}
