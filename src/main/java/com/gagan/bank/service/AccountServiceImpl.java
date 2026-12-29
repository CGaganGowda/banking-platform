package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.enums.Channel;
import com.gagan.bank.enums.InitiatedBy;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.exception.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.security.AuthenticationUtils;
import com.gagan.bank.service.generator.TransactionReferenceGenerator;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@Slf4j
@AllArgsConstructor
@Service
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final ModelMapper modelMapper;
    private final TransactionRepository transactionRepository;
    private final TransactionReferenceGenerator referenceGenerator;


    private static final long MIN_ACCOUNT_NUMBER = 100_000_000_000L;
    private static final long MAX_ACCOUNT_NUMBER = 1_000_000_000_000L;
    private static final int MAX_ACCOUNT_LIMIT = 5;
    private static final int MAX_GENERATION_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();


    @Transactional
    @Override
    public AccountCreateResponseDto createAccount(AccountCreateRequestDto accountCreateRequestDto,Authentication authentication) {

        Customer customer = validateCustomer(accountCreateRequestDto.getCustomer_id());

        String authenticatedUsername = authentication.getName();
        String customerOwnerUsername = customer.getUser().getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername)) {
            throw new AccessDeniedException("You are not authorized to create an account for this customer");
        }

        validateTotalAccountLimit(customer.getId());
        validateAccountLimit(customer.getId(), accountCreateRequestDto.getAccountType());
        validateMinimumOpeningBalance(accountCreateRequestDto.getAccountType(), accountCreateRequestDto.getAmount());

        Account account = buildAccount(customer,accountCreateRequestDto);
        Account saved = saveWithUniqueAccountNumber(account);
        recordOpeningDeposit(saved);
        return mapToAccountCreateResponseDto(saved);
    }

    @Transactional(readOnly = true)
    @Override
    public AccountDto getAccount(String accountNo, Authentication authentication) {
        Account account = accountRepository.findByAccountNumber(accountNo).orElseThrow(
                () -> new AccountNotFoundException("Account not found with account no: "+accountNo)
        );

        String authenticatedUsername = authentication.getName();

        String accountOwnerUsername = account.getCustomer()
                .getUser()
                .getUsername();

        if (!authenticatedUsername.equals(accountOwnerUsername) && !AuthenticationUtils.isAdmin(authentication)) {
            throw new AccessDeniedException("You are not authorized to access this account");
        }

        return toAccountDto(account);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountDto> getAllAccounts(Long customerId,Pageable pageable,Authentication authentication) {

        Customer customer = validateCustomer(customerId);

        String authenticatedUsername = authentication.getName();

        String customerOwnerUsername = customer.getUser()
                .getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername) && !AuthenticationUtils.isAdmin(authentication)) {
            throw new AccessDeniedException("You are not authorized to access these accounts");
        }

        Page<Account> accounts = accountRepository.findByCustomer_Id(customerId,pageable);
        return accounts.map(this::toAccountDto);
    }

    @Transactional
    @Override
    public AccountDto updateAccountStatus(AccountStatusUpdateDto accountStatusUpdateDto) {
        Account account = accountRepository.findByAccountNumber(accountStatusUpdateDto.getAccountNumber()).orElseThrow(
                () ->  new  AccountNotFoundException("Account not found with accountNo: "+accountStatusUpdateDto.getAccountNumber())
        );

        validateStatusTransition(account.getAccountStatus(), accountStatusUpdateDto.getAccountStatus());

        account.setAccountStatus(accountStatusUpdateDto.getAccountStatus());
        return toAccountDto(account);
    }

    @Transactional
    @Override
    public void closeAccount(String accountNo) {
        Account account = accountRepository.findByAccountNumber(accountNo).orElseThrow(
                () -> new AccountNotFoundException("Account not found with account no: "+accountNo)
        );
        if(account.getAccountStatus().equals(AccountStatus.CLOSED)){
            throw new InvalidAccountStatusException("Account is already closed");
        }
        if(account.getBalance().compareTo(BigDecimal.ZERO)!=0){
            throw new AccountStatusUpdateBalanceException("Kindly withdraw the balance from the account");
        }
        account.setAccountStatus(AccountStatus.CLOSED);
    }

    @Transactional
    @Override
    public void deposit(Account account, BigDecimal amount) {
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);
    }

    @Transactional
    @Override
    public void withdrawal(Account account, BigDecimal amount) {
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);
    }

    @Transactional
    @Override
    public void transfer(Account source, Account destination, BigDecimal amount) {
        debit(source, amount);
        credit(destination, amount);
    }

    @Transactional
    @Override
    public void refund(TransactionValidationContext transactionValidationContext) {
        BigDecimal amount = transactionValidationContext.getOriginalTransaction().getAmount();

        debitCompensation(transactionValidationContext.getPrimaryAccount(), amount);
        creditCompensation(transactionValidationContext.getSecondaryAccount(), amount);
    }

    @Transactional
    @Override
    public void reversal(TransactionValidationContext transactionValidationContext) {
        BigDecimal amount = transactionValidationContext.getOriginalTransaction().getAmount();

        debitCompensation(transactionValidationContext.getPrimaryAccount(), amount);
        creditCompensation(transactionValidationContext.getSecondaryAccount(), amount);
    }

    private void debitCompensation(Account account, BigDecimal amount) {
        if(account!=null){
            debit(account, amount);
        }
    }

    private void creditCompensation(Account account, BigDecimal amount) {
        if(account!=null){
            credit(account, amount);
        }
    }

    private void debit(Account account, BigDecimal amount) {
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);
    }

    private void credit(Account account, BigDecimal amount) {
       account.setBalance(account.getBalance().add(amount));
       accountRepository.save(account);
    }

    private Customer validateCustomer(Long customerId) {
        return customerRepository.findById(customerId).orElseThrow(
                () -> new CustomerNotFoundException("Customer not found with id: " + customerId)
        );
    }

    private void validateAccountLimit(Long customerId, AccountType accountType) {
        int count = accountRepository.countByCustomer_IdAndAccountType(customerId,accountType);

        Integer maxAllowed = ACCOUNT_LIMITS.get(accountType);
        if(maxAllowed == null){
            throw new IllegalArgumentException("Unsupported account type: " + accountType);
        }

        if(count >= maxAllowed){
            throw new AccountCountLimitExceedException("Account limit exceeded for type : "+accountType);
        }
    }

    private void validateMinimumOpeningBalance(AccountType accountType, BigDecimal balance) {
        BigDecimal minimumBalance = MINIMUM_BALANCE.get(accountType);
        if(minimumBalance != null && balance.compareTo(minimumBalance)<0){
            throw new MinimumBalanceException("Minimum balance for account type : "+accountType+" is: "+minimumBalance);
        }
    }
    private void validateTotalAccountLimit(Long customerId){
        int count = accountRepository.countByCustomer_Id(customerId);
        if(count >= MAX_ACCOUNT_LIMIT){
            throw new MaxAccountLimitException("Maximum no. of account limit to customer exceeded");
        }
    }

    private void validateStatusTransition(AccountStatus currentStatus,
                                          AccountStatus newStatus) {

        if (currentStatus == newStatus) {
            throw new InvalidAccountStatusException(
                    "Account is already in " + currentStatus + " status"
            );
        }

        Set<AccountStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());

        if (!allowedStatuses.contains(newStatus)) {
            throw new InvalidAccountStatusException(
                    "Cannot change account status from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }

    /**
     * The opening balance must not appear out of nowhere: it is written to the transaction history as a
     * completed DEPOSIT so that balances can always be reconciled against transactions.
     */
    private void recordOpeningDeposit(Account account) {
        LocalDateTime now = LocalDateTime.now();
        Transaction openingDeposit = new Transaction();
        openingDeposit.setReferenceNumber(referenceGenerator.generateReferenceNumber());
        openingDeposit.setTransactionType(TransactionType.DEPOSIT);
        openingDeposit.setTransactionStatus(TransactionStatus.SUCCESS);
        openingDeposit.setAmount(account.getBalance());
        openingDeposit.setCurrency(account.getCurrency());
        openingDeposit.setChannel(Channel.WEB);
        openingDeposit.setInitiatedBy(InitiatedBy.CUSTOMER);
        openingDeposit.setDestinationAccount(account);
        openingDeposit.setRemarks("Opening balance");
        openingDeposit.setCompletedAt(now);
        transactionRepository.save(openingDeposit);
    }

    private Account buildAccount(Customer customer, AccountCreateRequestDto accountCreateRequestDto){
        Account account = new Account();
        account.setAccountType(accountCreateRequestDto.getAccountType());
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setBalance(accountCreateRequestDto.getAmount());
        account.setCustomer(customer);
        return account;
    }

    private Account saveWithUniqueAccountNumber(Account account) {
        for (int attempt = 1; attempt <= MAX_GENERATION_ATTEMPTS; attempt++) {
            String candidate = generateAccountNumber();
            // Cheap pre-check: on PostgreSQL a unique-violation aborts the surrounding transaction, so the
            // catch below can only recover from the rare race where another request takes the number first.
            if (accountRepository.existsByAccountNumber(candidate)) {
                log.warn("Account number collision on attempt {}, retrying", attempt);
                continue;
            }
            account.setAccountNumber(candidate);
            try {
                return accountRepository.saveAndFlush(account);
            } catch (DataIntegrityViolationException e) {
                log.warn("Account number collision on attempt {}, retrying", attempt);
            }
        }
        throw new AccountNumberGenerationException(
                "Unable to generate a unique account number after " + MAX_GENERATION_ATTEMPTS + " attempts");
    }

    private String generateAccountNumber() {
        long number = RANDOM.nextLong(MIN_ACCOUNT_NUMBER, MAX_ACCOUNT_NUMBER);
        return String.valueOf(number);
    }

    private static final Map<AccountType, Integer> ACCOUNT_LIMITS = Map.of(
            AccountType.SAVINGS, 2,
            AccountType.CURRENT, 2,
            AccountType.FIXED_DEPOSIT, 1
    );

    private static final Map<AccountType, BigDecimal> MINIMUM_BALANCE = Map.of(
            AccountType.CURRENT,BigDecimal.valueOf(1000L)
    );

    private static final Map<AccountStatus, Set<AccountStatus>> ALLOWED_TRANSITIONS =
            Map.of(
                    AccountStatus.ACTIVE,
                    Set.of(AccountStatus.INACTIVE, AccountStatus.FROZEN),

                    AccountStatus.INACTIVE,
                    Set.of(AccountStatus.ACTIVE),

                    AccountStatus.FROZEN,
                    Set.of(AccountStatus.ACTIVE),

                    AccountStatus.CLOSED,
                    Set.of()
            );
    private AccountCreateResponseDto mapToAccountCreateResponseDto(Account saved){
        AccountCreateResponseDto accountCreateResponseDto = modelMapper.map(saved, AccountCreateResponseDto.class);
        accountCreateResponseDto.setCustomer_id(saved.getCustomer().getId());
        return accountCreateResponseDto;
    }

    private AccountDto toAccountDto(Account account){
        AccountDto accountDto = new AccountDto();
        if(account != null){
            accountDto.setAccountNumber(account.getAccountNumber());
            accountDto.setBalance(account.getBalance());
            accountDto.setAccountStatus(account.getAccountStatus());
            accountDto.setCustomer_id(account.getCustomer().getId());
            accountDto.setAccountType(account.getAccountType());
        }
        return accountDto;
    }
}
