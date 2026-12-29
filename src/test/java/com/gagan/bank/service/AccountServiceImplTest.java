package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.Role;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.exception.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.service.generator.TransactionReferenceGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class AccountServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private TransactionReferenceGenerator referenceGenerator;
    @Mock
    private Authentication authentication;
    @InjectMocks
    private AccountServiceImpl accountService;


    @Test
    void shouldReturnAccountWhenAccountNumberExists(){

        Account account = Account.builder()
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST001")
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .customer(buildCustomer())
                .build();
        accountRepository.save(account);

        when(authentication.getName()).thenReturn("account_test");
        when(accountRepository.findByAccountNumber(account.getAccountNumber())).thenReturn(Optional.of(account));
        AccountDto accountDto = accountService.getAccount(account.getAccountNumber(),authentication);

        assertNotNull(accountDto);
        assertEquals(AccountStatus.ACTIVE, accountDto.getAccountStatus());
        assertEquals("TEST001", accountDto.getAccountNumber());
        assertEquals(1L, accountDto.getCustomer_id());
        verify(accountRepository).findByAccountNumber(account.getAccountNumber());
        verify(authentication).getName();
    }

    @Test
    void shouldThrowAccountNotFoundExceptionWhenAccountNumberDoesNotExist(){

        String accountNumber = "TEST001";
        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> accountService.getAccount(accountNumber,authentication));

        assertTrue(exception.getMessage().contains("Account not found"));
        verify(accountRepository).findByAccountNumber(accountNumber);
    }

    @Test
    void shouldReturnAllAccountsForCustomer(){

        Customer customer = buildCustomer();
        Long customerId = customer.getId();

        Account account1 = Account.builder()
                .accountId(1L)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST001")
                .balance(new BigDecimal("5000"))
                .currency(Currency.INR)
                .customer(customer)
                .build();
        Account account2 = Account.builder()
                .accountId(2L)
                .accountType(AccountType.CURRENT)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST002")
                .balance(new BigDecimal("10000"))
                .currency(Currency.INR)
                .customer(customer)
                .build();

        Pageable pageable = PageRequest.of(0,2);

        Page<Account> accountPage = new PageImpl<>(List.of(account1, account2), pageable, 2);

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(accountRepository.findByCustomer_Id(customerId,pageable)).thenReturn(accountPage);
        when(authentication.getName()).thenReturn("account_test");

        Page<AccountDto> result = accountService.getAllAccounts(customerId, pageable,authentication);

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        assertEquals(2, result.getContent().size());

        AccountDto first = result.getContent().getFirst();
        assertEquals("TEST001", first.getAccountNumber());
        assertEquals(AccountType.SAVINGS, first.getAccountType());
        assertEquals(AccountStatus.ACTIVE, first.getAccountStatus());
        assertEquals(new BigDecimal("5000"), first.getBalance());
        assertEquals(customerId, first.getCustomer_id());

        AccountDto second = result.getContent().get(1);
        assertEquals("TEST002", second.getAccountNumber());
        assertEquals(AccountType.CURRENT, second.getAccountType());
        assertEquals(AccountStatus.ACTIVE, second.getAccountStatus());
        assertEquals(new BigDecimal("10000"), second.getBalance());
        assertEquals(customerId, second.getCustomer_id());

        verify(customerRepository).findById(customerId);
        verify(accountRepository).findByCustomer_Id(customerId, pageable);
    }
    @Test
    void shouldThrowCustomerNotFoundExceptionWhenGettingAllAccountsForUnknownCustomer() {
        Long customerId = 999L;
        Pageable pageable = PageRequest.of(0, 10);

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        CustomerNotFoundException exception = assertThrows(CustomerNotFoundException.class, () -> accountService.getAllAccounts(customerId, pageable,authentication));

        assertEquals("Customer not found with id: " + customerId, exception.getMessage());

        verify(customerRepository).findById(customerId);
        verify(accountRepository, never()).findByCustomer_Id(anyLong(), any(Pageable.class));
    }
    @Test
    void shouldUpdateAccountStatusWhenTransitionIsAllowed() {

        String accountNumber = "123456789012";

        Customer customer = buildCustomer();

        Account account = Account.builder()
                .accountId(10L)
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000"))
                .customer(customer)
                .build();

        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber(accountNumber);
        request.setAccountStatus(AccountStatus.FROZEN);

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        AccountDto result = accountService.updateAccountStatus(request);

        assertNotNull(result);
        assertEquals(accountNumber, result.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, result.getAccountStatus());
        assertEquals(AccountType.SAVINGS, result.getAccountType());
        assertEquals(new BigDecimal("5000"), result.getBalance());
        assertEquals(1L, result.getCustomer_id());
        assertEquals(AccountStatus.FROZEN, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }
    @Test
    void shouldThrowExceptionWhenAccountStatusTransitionIsNotAllowed() {

        String accountNumber = "123456789012";

        Customer customer = buildCustomer();

        Account account = Account.builder()
                .accountId(10L)
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000"))
                .customer(customer)
                .build();

        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber(accountNumber);
        request.setAccountStatus(AccountStatus.CLOSED);

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> accountService.updateAccountStatus(request));

        assertEquals("Cannot change account status from ACTIVE to CLOSED", exception.getMessage());

        assertEquals(AccountStatus.ACTIVE, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }

    @Test
    void shouldThrowExceptionWhenAccountStatusIsAlreadySame() {

        String accountNumber = "123456789012";

        Customer customer = buildCustomer();

        Account account = Account.builder()
                .accountId(10L)
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000"))
                .customer(customer)
                .build();

        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber(accountNumber);
        request.setAccountStatus(AccountStatus.ACTIVE);

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> accountService.updateAccountStatus(request));

        assertEquals("Account is already in ACTIVE status", exception.getMessage());
        assertEquals(AccountStatus.ACTIVE, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }

    @Test
    void shouldThrowAccountNotFoundExceptionWhenUpdatingUnknownAccountStatus() {

        String accountNumber = "123456789012";

        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber(accountNumber);
        request.setAccountStatus(AccountStatus.FROZEN);

        when(accountRepository.findByAccountNumber(accountNumber)) .thenReturn(Optional.empty());

        AccountNotFoundException exception = assertThrows(AccountNotFoundException.class,() -> accountService.updateAccountStatus(request));

        assertEquals("Account not found with accountNo: " + accountNumber,exception.getMessage());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }
    @Test
    void shouldCloseAccountWhenBalanceIsZero(){

        String accountNumber = "TEST001";
        Customer customer  = buildCustomer();

        Account account = Account.builder()
                        .accountId(10L)
                        .accountNumber(accountNumber)
                        .accountType(AccountType.SAVINGS)
                        .accountStatus(AccountStatus.ACTIVE)
                        .balance(BigDecimal.ZERO)
                        .customer(customer)
                        .build();

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        accountService.closeAccount(accountNumber);

        assertEquals(AccountStatus.CLOSED, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }
    @Test
    void shouldThrowExceptionWhenClosingAlreadyClosedAccount(){
        String accountNumber = "TEST001";
        Customer customer  = buildCustomer();

        Account account = Account.builder()
                .accountId(10L)
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.CLOSED)
                .balance(BigDecimal.ZERO)
                .customer(customer)
                .build();

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> accountService.closeAccount(accountNumber));

        assertEquals("Account is already closed", exception.getMessage());
        assertEquals(AccountStatus.CLOSED, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }
    @Test
    void shouldThrowExceptionWhenClosingAccountWithNonZeroBalance(){
        String accountNumber = "TEST001";
        Customer customer  = buildCustomer();

        Account account = Account.builder()
                .accountId(10L)
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(BigDecimal.ONE)
                .customer(customer)
                .build();

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

        AccountStatusUpdateBalanceException exception = assertThrows(AccountStatusUpdateBalanceException.class, () -> accountService.closeAccount(accountNumber));

        assertEquals("Kindly withdraw the balance from the account", exception.getMessage());
        assertNotEquals(AccountStatus.CLOSED, account.getAccountStatus());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }

    @Test
    void shouldThrowAccountNotFoundExceptionWhenClosingUnknownAccount(){
        String accountNumber = "TEST001";

        when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.empty());

        AccountNotFoundException exception = assertThrows(AccountNotFoundException.class,() -> accountService.closeAccount(accountNumber));

        assertEquals("Account not found with account no: " + accountNumber,exception.getMessage());
        verify(accountRepository).findByAccountNumber(accountNumber);
    }
    @Test
    void shouldDepositAmountAndSaveAccount(){

        Account account = Account.builder()
                .accountNumber("123456789012")
                .balance(new BigDecimal("5000.00"))
                .build();

        BigDecimal depositAmount = new BigDecimal("1500.00");

        accountService.deposit(account, depositAmount);

        assertEquals(new BigDecimal("6500.00"), account.getBalance());
        verify(accountRepository).save(account);
    }
    @Test
    void shouldWithdrawAmountAndSaveAccount(){
        Account account = Account.builder()
                .accountNumber("123456789012")
                .balance(new BigDecimal("5000.00"))
                .build();

        BigDecimal withdrawalAmount = new BigDecimal("2000.00");

        accountService.withdrawal(account, withdrawalAmount);

        assertEquals(new BigDecimal("3000.00"), account.getBalance());
        verify(accountRepository).save(account);
    }
    @Test
    void shouldTransferAmountFromSourceToDestinationAndSaveBothAccounts(){
        Account source = Account.builder()
                .accountNumber("ACC001")
                .balance(new BigDecimal("5000.00"))
                .build();
        Account destination = Account.builder()
                .accountNumber("ACC002")
                .balance(new BigDecimal("4000.00"))
                .build();

        BigDecimal transferAmount = new BigDecimal("2000.00");

        accountService.transfer(source, destination, transferAmount);

        assertEquals(new BigDecimal("3000.00"), source.getBalance());
        assertEquals(new BigDecimal("6000.00"), destination.getBalance());
        verify(accountRepository).save(source);
        verify(accountRepository).save(destination);
    }

    @Test
    void shouldDebitPrimaryAccountWhenRefundingToBank() {

        Account customerAccount = Account.builder()
                .accountNumber("123456789012")
                .balance(new BigDecimal("10000.00"))
                .build();

        Transaction originalTransaction = Transaction.builder()
                .amount(new BigDecimal("2500.00"))
                .build();

        TransactionValidationContext context = TransactionValidationContext.builder()
                                .originalTransaction(originalTransaction)
                                .primaryAccount(customerAccount)
                                .secondaryAccount(null)
                                .build();

        accountService.refund(context);

        assertEquals(new BigDecimal("7500.00"), customerAccount.getBalance());
        verify(accountRepository).save(customerAccount);
    }

    @Test
    void shouldCreditSecondaryAccountWhenRefundingFromBank() {

        Account customerAccount = Account.builder()
                .accountNumber("123456789012")
                .balance(new BigDecimal("5000.00"))
                .build();

        Transaction originalTransaction = Transaction.builder()
                .amount(new BigDecimal("2500.00"))
                .build();

        TransactionValidationContext context = TransactionValidationContext.builder()
                        .originalTransaction(originalTransaction)
                        .primaryAccount(null)
                        .secondaryAccount(customerAccount)
                        .build();

        accountService.refund(context);

        assertEquals(new BigDecimal("7500.00"), customerAccount.getBalance());
        verify(accountRepository).save(customerAccount);
    }
    @Test
    void shouldDebitPrimaryAccountWhenReversingToBank(){
        Account customerAccount = Account.builder()
                .accountNumber("TEST001")
                .balance(new BigDecimal("10000.00"))
                .build();

        Transaction originalTransaction = Transaction.builder()
                .amount(new BigDecimal("2500.00"))
                .build();

        TransactionValidationContext context = TransactionValidationContext.builder()
                .originalTransaction(originalTransaction)
                .primaryAccount(customerAccount)
                .secondaryAccount(null)
                .build();

        accountService.reversal(context);

        assertEquals(new BigDecimal("7500.00"), customerAccount.getBalance());
        verify(accountRepository).save(customerAccount);
    }
    @Test
    void shouldCreditSecondaryAccountWhenReversingFromBank(){
        Account customerAccount = Account.builder()
                .accountNumber("TEST001")
                .balance(new BigDecimal("10000.00"))
                .build();

        Transaction originalTransaction = Transaction.builder()
                .amount(new BigDecimal("2500.00"))
                .build();

        TransactionValidationContext context = TransactionValidationContext.builder()
                .originalTransaction(originalTransaction)
                .primaryAccount(null)
                .secondaryAccount(customerAccount)
                .build();

        accountService.reversal(context);

        assertEquals(new BigDecimal("12500.00"), customerAccount.getBalance());
        verify(accountRepository).save(customerAccount);
    }
    @Test
    void shouldThrowCustomerNotFoundExceptionWhenCreatingAccountForUnknownCustomer(){
        Long customerId = 99L;

        AccountCreateRequestDto requestDto = new AccountCreateRequestDto(AccountType.SAVINGS,new BigDecimal("2000"),customerId);

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        CustomerNotFoundException exception = assertThrows(CustomerNotFoundException.class, () -> accountService.createAccount(requestDto,authentication));

        assertTrue(exception.getMessage().contains("Customer not found with id: "));
        verify(customerRepository).findById(customerId);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldThrowExceptionWhenCustomerHasReachedMaximumAccountLimit(){

        Customer customer = buildCustomer();

        AccountCreateRequestDto requestDto = new AccountCreateRequestDto(AccountType.SAVINGS,new BigDecimal("2000"),customer.getId());

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(5);
        when(authentication.getName()).thenReturn("account_test");

        MaxAccountLimitException exception = assertThrows(MaxAccountLimitException.class, () -> accountService.createAccount(requestDto,authentication));

        assertTrue(exception.getMessage().contains("Maximum no. of account limit to customer exceeded"));
        verify(customerRepository).findById(customer.getId());
        verify(accountRepository).countByCustomer_Id(customer.getId());
    }
    @Test
    void shouldThrowExceptionWhenCustomerHasReachedAccountTypeLimit(){

        Customer customer = buildCustomer();

        AccountCreateRequestDto requestDto = new AccountCreateRequestDto(AccountType.SAVINGS,new BigDecimal("2000"),customer.getId());

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(3);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(),requestDto.getAccountType())).thenReturn(3);
        when(authentication.getName()).thenReturn("account_test");

        AccountCountLimitExceedException exception = assertThrows(AccountCountLimitExceedException.class,() -> accountService.createAccount(requestDto,authentication));

        assertTrue(exception.getMessage().contains("Account limit exceeded for type"));
        verify(customerRepository).findById(customer.getId());
        verify(accountRepository).countByCustomer_IdAndAccountType(customer.getId(),requestDto.getAccountType());
    }
    @Test
    void shouldThrowExceptionWhenCurrentAccountOpeningBalanceIsBelowMinimum(){
        Customer customer = buildCustomer();

        AccountCreateRequestDto requestDto = new AccountCreateRequestDto(AccountType.CURRENT,new BigDecimal("200"),customer.getId());

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(3);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(),requestDto.getAccountType())).thenReturn(1);
        when(authentication.getName()).thenReturn("account_test");

        MinimumBalanceException exception = assertThrows(MinimumBalanceException.class, () -> accountService.createAccount(requestDto,authentication));

        assertTrue(exception.getMessage().contains("Minimum balance for account type"));
        verify(customerRepository).findById(customer.getId());
        verify(accountRepository).countByCustomer_IdAndAccountType(customer.getId(),requestDto.getAccountType());
        verify(accountRepository).countByCustomer_IdAndAccountType(customer.getId(),requestDto.getAccountType());

    }
    @Test
    void shouldCreateAccountSuccessfully() {

        Customer customer = buildCustomer();

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setCustomer_id(customer.getId());
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("5000.00"));

        AccountCreateResponseDto responseDto = new AccountCreateResponseDto();

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(0);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS)).thenReturn(0);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(modelMapper.map(any(Account.class), eq(AccountCreateResponseDto.class))).thenReturn(responseDto);
        when(authentication.getName()).thenReturn("account_test");

        AccountCreateResponseDto result = accountService.createAccount(request,authentication);

        assertSame(responseDto, result);

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);

        verify(accountRepository).saveAndFlush(accountCaptor.capture());

        Account savedAccount = accountCaptor.getValue();

        assertEquals(AccountType.SAVINGS, savedAccount.getAccountType());
        assertEquals(AccountStatus.ACTIVE, savedAccount.getAccountStatus());
        assertEquals(new BigDecimal("5000.00"), savedAccount.getBalance());
        assertSame(customer, savedAccount.getCustomer());
        assertNotNull(savedAccount.getAccountNumber());
        verify(customerRepository).findById(customer.getId());
        verify(accountRepository).countByCustomer_Id(customer.getId());
        verify(accountRepository).countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS);
        verify(modelMapper).map(savedAccount, AccountCreateResponseDto.class);
    }
    @Test
    void shouldRetryAccountNumberGenerationWhenAccountNumberCollides() {

        Customer customer = buildCustomer();

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setCustomer_id(customer.getId());
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("5000.00"));

        AccountCreateResponseDto responseDto = new AccountCreateResponseDto();

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(0);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS)).thenReturn(0);
        when(accountRepository.saveAndFlush(any(Account.class))).thenThrow(new DataIntegrityViolationException("Duplicate account number")).thenAnswer(invocation -> invocation.getArgument(0));
        when(modelMapper.map(any(Account.class), eq(AccountCreateResponseDto.class))).thenReturn(responseDto);
        when(authentication.getName()).thenReturn("account_test");

        AccountCreateResponseDto result = accountService.createAccount(request,authentication);

        assertSame(responseDto, result);
        verify(accountRepository, times(2)).saveAndFlush(any(Account.class));
        verify(modelMapper).map(any(Account.class), eq(AccountCreateResponseDto.class));
    }
    @Test
    void shouldThrowAccountNumberGenerationExceptionAfterAllAttemptsFail() {
        Customer customer = buildCustomer();

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setCustomer_id(customer.getId());
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("5000.00"));

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(0);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS)).thenReturn(0);
        when(accountRepository.saveAndFlush(any(Account.class))).thenThrow(new DataIntegrityViolationException("Duplicate account number"));
        when(authentication.getName()).thenReturn("account_test");

        AccountNumberGenerationException exception = assertThrows(AccountNumberGenerationException.class, () -> accountService.createAccount(request,authentication));

        assertEquals("Unable to generate a unique account number after 5 attempts", exception.getMessage());
        verify(accountRepository, times(5)).saveAndFlush(any(Account.class));
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldThrowAccessDeniedExceptionWhenAuthenticatedCustomerDoesNotOwnAccountCustomer() {
        Long customerId = 1L;

        Customer customer = buildCustomer();

        AccountCreateRequestDto requestDto = new AccountCreateRequestDto(
                AccountType.SAVINGS,
                new BigDecimal("5000"),
                customerId
        );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(authentication.getName())
                .thenReturn("different_customer");

        AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> accountService.createAccount(requestDto, authentication));

        assertEquals(
                "You are not authorized to create an account for this customer",
                exception.getMessage()
        );

        verify(customerRepository).findById(customerId);
        verify(accountRepository, never()).countByCustomer_Id(customerId);
        verify(accountRepository, never())
                .countByCustomer_IdAndAccountType(customerId, AccountType.SAVINGS);
        verify(accountRepository, never()).saveAndFlush(any(Account.class));
        verifyNoInteractions(modelMapper);
    }


    private Customer buildCustomer(){
            User user = User.builder()
                    .username("account_test")
                    .password("Account@123")
                    .role(Role.ROLE_CUSTOMER)
                    .build();

            return Customer.builder()
                    .id(1L)
                    .firstName("Customer")
                    .lastName("Test")
                    .user(user)
                    .email("account.test@hotmail.com")
                    .phone("0987654321")
                    .build();
    }



    @Test
    void shouldAllowAdminToReadAnyAccount() {
        Account account = Account.builder()
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST001")
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .customer(buildCustomer())
                .build();

        when(authentication.getName()).thenReturn("some_admin");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))).when(authentication).getAuthorities();
        when(accountRepository.findByAccountNumber("TEST001")).thenReturn(Optional.of(account));

        AccountDto accountDto = accountService.getAccount("TEST001", authentication);

        assertEquals("TEST001", accountDto.getAccountNumber());
    }

    @Test
    void shouldRecordOpeningBalanceAsCompletedDepositTransaction() {
        Customer customer = buildCustomer();

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setCustomer_id(customer.getId());
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("5000.00"));

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(0);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS)).thenReturn(0);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(modelMapper.map(any(Account.class), eq(AccountCreateResponseDto.class))).thenReturn(new AccountCreateResponseDto());
        when(referenceGenerator.generateReferenceNumber()).thenReturn("TXN20261031OPENING1");
        when(authentication.getName()).thenReturn("account_test");

        accountService.createAccount(request, authentication);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        Transaction openingDeposit = captor.getValue();

        assertEquals(TransactionType.DEPOSIT, openingDeposit.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS, openingDeposit.getTransactionStatus());
        assertEquals(new BigDecimal("5000.00"), openingDeposit.getAmount());
        assertEquals(Currency.INR, openingDeposit.getCurrency());
        assertEquals("TXN20261031OPENING1", openingDeposit.getReferenceNumber());
        assertNotNull(openingDeposit.getDestinationAccount());
        assertNull(openingDeposit.getSourceAccount());
        assertNotNull(openingDeposit.getCompletedAt());
    }

    @Test
    void shouldSkipGeneratedAccountNumberThatAlreadyExistsWithoutHittingTheDatabaseConstraint() {
        Customer customer = buildCustomer();

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setCustomer_id(customer.getId());
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("5000.00"));

        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(accountRepository.countByCustomer_Id(customer.getId())).thenReturn(0);
        when(accountRepository.countByCustomer_IdAndAccountType(customer.getId(), AccountType.SAVINGS)).thenReturn(0);
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(true, false);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(modelMapper.map(any(Account.class), eq(AccountCreateResponseDto.class))).thenReturn(new AccountCreateResponseDto());
        when(authentication.getName()).thenReturn("account_test");

        accountService.createAccount(request, authentication);

        verify(accountRepository, times(2)).existsByAccountNumber(anyString());
        verify(accountRepository, times(1)).saveAndFlush(any(Account.class));
    }
}
