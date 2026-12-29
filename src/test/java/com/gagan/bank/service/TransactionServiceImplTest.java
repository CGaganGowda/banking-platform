package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.*;
import com.gagan.bank.exception.*;
import com.gagan.bank.factory.TransactionFactory;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.validation.business.TransactionBusinessValidator;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
public class TransactionServiceImplTest {

    @Mock
    private TechnicalValidationService technicalValidationService;
    @Mock
    private TransactionFactory transactionFactory;
    @Mock
    private TransactionPersistenceService transactionPersistenceService;
    @Mock
    private TransactionBusinessValidator transactionBusinessValidator;
    @Mock
    private AccountService accountService;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private Authentication authentication;
    @InjectMocks
    private TransactionServiceImpl transactionServiceImpl;

    @Nested
    class DepositTests {
        @Test
        void shouldProcessDepositSuccessfully() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");
            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .balance(new BigDecimal("3000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            DepositRequestDto depositRequestDto = new DepositRequestDto();
            depositRequestDto.setAccountNumber(accountNumber);
            depositRequestDto.setAmount(depositAmount);
            depositRequestDto.setRemarks("Transaction Service Deposit Test");
            depositRequestDto.setChannel(Channel.ATM);

            Transaction transaction = mock(Transaction.class);
            Transaction successTransaction = mock(Transaction.class);
            TransactionResponseDto responseDto = mock(TransactionResponseDto.class);

            TransactionValidationContext context = TransactionValidationContext.builder()
                    .primaryAccount(null)
                    .secondaryAccount(account)
                    .originalTransaction(null)
                    .build();

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenReturn(context);
            when(transactionPersistenceService.markSuccess(transaction.getTransactionId())).thenReturn(successTransaction);
            when(modelMapper.map(successTransaction, TransactionResponseDto.class)).thenReturn(responseDto);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());

            TransactionResponseDto result = transactionServiceImpl.deposit(depositRequestDto,authentication);

            assertSame(responseDto, result);

            InOrder inOrder = inOrder(
                    technicalValidationService,
                    transactionFactory,
                    transactionPersistenceService,
                    transactionBusinessValidator,
                    accountService,
                    modelMapper
            );
            inOrder.verify(technicalValidationService).validateDeposit(depositRequestDto);
            inOrder.verify(transactionFactory).createDepositTransaction(depositRequestDto);
            inOrder.verify(transactionPersistenceService).createPending(transaction);
            inOrder.verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            inOrder.verify(transactionPersistenceService).updateAccountAssociation(transaction.getTransactionId(), null, account);
            inOrder.verify(accountService).deposit(account, depositAmount);
            inOrder.verify(transactionPersistenceService).markSuccess(transaction.getTransactionId());
            inOrder.verify(modelMapper).map(successTransaction, TransactionResponseDto.class);
        }

        @Test
        void shouldMarkTransactionFailAndRethrowExceptionWhenDepositBusinessValidationFails() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");

            DepositRequestDto depositRequestDto = new DepositRequestDto();
            depositRequestDto.setAccountNumber(accountNumber);
            depositRequestDto.setAmount(depositAmount);
            depositRequestDto.setRemarks("Transaction Service Deposit Test");
            depositRequestDto.setChannel(Channel.ATM);

            Transaction transaction = mock(Transaction.class);
            RuntimeException validationException = new AccountNotFoundException("Account Not Found");

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenThrow(validationException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.deposit(depositRequestDto,authentication));

            assertSame(validationException, exception);
            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionFactory).createDepositTransaction(depositRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            verify(transactionPersistenceService).markFailed(transaction.getTransactionId(), exception);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailAndRethrowExceptionWhenDepositBusinessValidationFails_1() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber, depositAmount, "Deposit Business Validation Fail Test", Channel.BRANCH);

            Transaction transaction = mock(Transaction.class);

            RuntimeException validationException = new InvalidAccountStatusException("Transactions are allowed only for ACTIVE accounts");

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenThrow(validationException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.deposit(depositRequestDto,authentication));

            assertSame(validationException, exception);
            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionFactory).createDepositTransaction(depositRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            verify(transactionPersistenceService).markFailed(transaction.getTransactionId(), exception);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailAndRethrowExceptionWhenDepositBusinessValidationFails_2() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber, depositAmount, "Deposit Business Validation Fail Test", Channel.BRANCH);

            Transaction transaction = mock(Transaction.class);

            RuntimeException validationException = new InvalidTransactionAmountException("Maximum deposit amount per transaction");

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenThrow(validationException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.deposit(depositRequestDto,authentication));

            assertSame(validationException, exception);
            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionFactory).createDepositTransaction(depositRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            verify(transactionPersistenceService).markFailed(transaction.getTransactionId(), exception);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailAndRethrowExceptionWhenDepositWhenUpdateAccountAssociationFail() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");
            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .currency(Currency.INR)
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .balance(new BigDecimal("5000"))
                    .customer(buildCustomer())
                    .build();

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber, depositAmount, "Deposit Business Validation Fail Test", Channel.BRANCH);

            Transaction transaction = mock(Transaction.class);
            Long transactionId = transaction.getTransactionId();
            when(transaction.getTransactionId()).thenReturn(transactionId);

            RuntimeException validationException = new TransactionNotFoundException("Transaction Not Found");

            TransactionValidationContext context = TransactionValidationContext.builder()
                    .primaryAccount(null)
                    .secondaryAccount(account)
                    .originalTransaction(null)
                    .build();

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenReturn(context);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());
            doThrow(validationException).when(transactionPersistenceService).updateAccountAssociation(transactionId, null, account);

            assertThrows(RuntimeException.class, () -> transactionServiceImpl.deposit(depositRequestDto,authentication));

            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionFactory).createDepositTransaction(depositRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            verify(transactionPersistenceService).markFailed(transactionId, validationException);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailAndRethrowExceptionWhenMarkSuccessOrchestrationFail() {
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");
            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .currency(Currency.INR)
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .balance(new BigDecimal("5000"))
                    .customer(buildCustomer())
                    .build();

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber, depositAmount, "Deposit Business Validation Fail Test", Channel.BRANCH);

            Transaction transaction = mock(Transaction.class);
            Long transactionId = transaction.getTransactionId();
            when(transaction.getTransactionId()).thenReturn(transactionId);

            RuntimeException validationException = new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");

            TransactionValidationContext context = TransactionValidationContext.builder()
                    .primaryAccount(null)
                    .secondaryAccount(account)
                    .originalTransaction(null)
                    .build();

            when(transactionFactory.createDepositTransaction(depositRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateDeposit(depositRequestDto)).thenReturn(context);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());
            doThrow(validationException).when(transactionPersistenceService).markSuccess(transactionId);

            assertThrows(RuntimeException.class, () -> transactionServiceImpl.deposit(depositRequestDto,authentication));

            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionFactory).createDepositTransaction(depositRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateDeposit(depositRequestDto);
            verify(transactionPersistenceService).updateAccountAssociation(transactionId, null, account);
            verify(accountService).deposit(account, depositAmount);
            verify(transactionPersistenceService).markFailed(transactionId, validationException);
            verifyNoInteractions(modelMapper);
        }

        @Test
        void shouldRejectDepositIntoAnotherCustomersAccountBeforeAnyValidationOrRecording() {
            DepositRequestDto depositRequestDto = new DepositRequestDto("ACC001", new BigDecimal("1000"), "Deposit ownership test", Channel.ATM);
            AccessDeniedException denied = new AccessDeniedException("You are not authorized to deposit into this account");

            when(authentication.getName()).thenReturn("different_customer");
            when(transactionBusinessValidator.authorizeAccountAccess("ACC001", "different_customer", "deposit into this account")).thenThrow(denied);

            AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> transactionServiceImpl.deposit(depositRequestDto, authentication));

            assertSame(denied, exception);
            verify(technicalValidationService).validateDeposit(depositRequestDto);
            verify(transactionBusinessValidator, never()).validateDeposit(any());
            verifyNoInteractions(transactionFactory, transactionPersistenceService, accountService, modelMapper);
        }
    }

    @Nested
    class WithdrawalTest {

        @Test
        void shouldProcessWithdrawalSuccessfully() {
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("1000");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto(accountNumber, withdrawalAmount, "Withdrawal Orchestration test", Channel.BRANCH);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(account)
                    .secondaryAccount(null)
                    .build();
            Transaction successTransaction = mock(Transaction.class);

            TransactionResponseDto responseDto = mock(TransactionResponseDto.class);

            when(transactionFactory.createWithdrawalTransaction(withdrawalRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto)).thenReturn(context);
            when(transactionPersistenceService.markSuccess(transactionId)).thenReturn(successTransaction);
            when(modelMapper.map(successTransaction, TransactionResponseDto.class)).thenReturn(responseDto);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());

            TransactionResponseDto result = transactionServiceImpl.withdrawal(withdrawalRequestDto,authentication);

            assertSame(responseDto, result);

            InOrder inOrder = inOrder(
                    technicalValidationService,
                    transactionFactory,
                    transactionPersistenceService,
                    transactionBusinessValidator,
                    accountService,
                    modelMapper
            );
            inOrder.verify(technicalValidationService).validateWithdrawal(withdrawalRequestDto);
            inOrder.verify(transactionFactory).createWithdrawalTransaction(withdrawalRequestDto);
            inOrder.verify(transactionPersistenceService).createPending(transaction);
            inOrder.verify(transactionBusinessValidator).validateWithdrawal(withdrawalRequestDto);
            inOrder.verify(transactionPersistenceService).updateAccountAssociation(transaction.getTransactionId(), account, null);
            inOrder.verify(accountService).withdrawal(account, withdrawalAmount);
            inOrder.verify(transactionPersistenceService).markSuccess(transaction.getTransactionId());
            inOrder.verify(modelMapper).map(successTransaction, TransactionResponseDto.class);
        }

        @Test
        void shouldMarkTransactionFailAndThrowExceptionWhenWithdrawalBusinessValidationFails() {
            String accountNumber = "ACC999";
            BigDecimal withdrawalAmount = new BigDecimal("1000");

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto(accountNumber, withdrawalAmount, "Withdrawal Orchestration test", Channel.BRANCH);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);

            RuntimeException validationException = new AccountNotFoundException("Account not found");

            when(transactionFactory.createWithdrawalTransaction(withdrawalRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto)).thenThrow(validationException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.withdrawal(withdrawalRequestDto,authentication));

            assertSame(validationException, exception);
            verify(technicalValidationService).validateWithdrawal(withdrawalRequestDto);
            verify(transactionFactory).createWithdrawalTransaction(withdrawalRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateWithdrawal(withdrawalRequestDto);
            verify(transactionPersistenceService).markFailed(transactionId, validationException);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailedAndThrowExceptionWhenUpdateAccountAssociationFails() {
            String accountNumber = "ACC999";
            BigDecimal withdrawalAmount = new BigDecimal("1000");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto(accountNumber, withdrawalAmount, "Withdrawal Orchestration test", Channel.BRANCH);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(account)
                    .secondaryAccount(null)
                    .build();

            RuntimeException validationException = new AccountNotFoundException("Account not found");

            when(transactionFactory.createWithdrawalTransaction(withdrawalRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto)).thenReturn(context);
            doThrow(validationException).when(transactionPersistenceService).updateAccountAssociation(transactionId, account, null);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.withdrawal(withdrawalRequestDto,authentication));
            assertSame(validationException, exception);
            verify(technicalValidationService).validateWithdrawal(withdrawalRequestDto);
            verify(transactionFactory).createWithdrawalTransaction(withdrawalRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateWithdrawal(withdrawalRequestDto);
            verify(transactionPersistenceService).markFailed(transactionId, exception);
            verifyNoInteractions(accountService, modelMapper);
        }

        @Test
        void shouldMarkTransactionFailedAndThrowExceptionWhenMarkSuccessFails() {
            String accountNumber = "ACC999";
            BigDecimal withdrawalAmount = new BigDecimal("1000");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto(accountNumber, withdrawalAmount, "Withdrawal Orchestration test", Channel.BRANCH);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(account)
                    .secondaryAccount(null)
                    .build();

            RuntimeException validationException = new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");

            when(transactionFactory.createWithdrawalTransaction(withdrawalRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto)).thenReturn(context);
            when(transactionPersistenceService.markSuccess(transactionId)).thenThrow(validationException);
            when(authentication.getName()).thenReturn(account.getCustomer().getUser().getUsername());

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.withdrawal(withdrawalRequestDto,authentication));
            assertSame(validationException, exception);
            verify(technicalValidationService).validateWithdrawal(withdrawalRequestDto);
            verify(transactionFactory).createWithdrawalTransaction(withdrawalRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateWithdrawal(withdrawalRequestDto);
            verify(transactionPersistenceService).updateAccountAssociation(transactionId, account, null);
            verify(accountService).withdrawal(account, withdrawalAmount);
            verify(transactionPersistenceService).markFailed(transactionId, exception);
            verifyNoInteractions(modelMapper);
        }

        @Test
        void shouldRejectWithdrawalFromAnotherCustomersAccountBeforeAnyValidationOrRecording() {
            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto("ACC001", new BigDecimal("1000"), "Withdrawal ownership test", Channel.BRANCH);
            AccessDeniedException denied = new AccessDeniedException("You are not authorized to withdraw from this account");

            when(authentication.getName()).thenReturn("different_customer");
            when(transactionBusinessValidator.authorizeAccountAccess("ACC001", "different_customer", "withdraw from this account")).thenThrow(denied);

            AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> transactionServiceImpl.withdrawal(withdrawalRequestDto, authentication));

            assertSame(denied, exception);
            verify(technicalValidationService).validateWithdrawal(withdrawalRequestDto);
            verify(transactionBusinessValidator, never()).validateWithdrawal(any());
            verifyNoInteractions(transactionFactory, transactionPersistenceService, accountService, modelMapper);
        }

        @Test
        void shouldLinkAuthorizedAccountAndCurrencyToPendingTransactionSoFailedAttemptsStayTraceable() {
            Account account = Account.builder()
                    .accountNumber("ACC001")
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("500"))
                    .currency(Currency.USD)
                    .customer(buildCustomer())
                    .build();
            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto("ACC001", new BigDecimal("1000"), "Insufficient funds", Channel.BRANCH);
            Transaction transaction = new Transaction();
            InsufficientBalanceException failure = new InsufficientBalanceException("Insufficient balance");

            when(authentication.getName()).thenReturn("account_test");
            when(transactionBusinessValidator.authorizeAccountAccess("ACC001", "account_test", "withdraw from this account")).thenReturn(account);
            when(transactionFactory.createWithdrawalTransaction(withdrawalRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto)).thenThrow(failure);

            assertThrows(InsufficientBalanceException.class, () -> transactionServiceImpl.withdrawal(withdrawalRequestDto, authentication));

            assertSame(account, transaction.getSourceAccount());
            assertNull(transaction.getDestinationAccount());
            assertEquals(Currency.USD, transaction.getCurrency());
            verify(transactionPersistenceService).markFailed(any(), eq(failure));
        }
    }

    @Nested
    class TransferTests {

        @Test
        void shouldProcessTransferSuccessfully() {
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");
            Account source = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .balance(new BigDecimal("10000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            Account destination = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .balance(new BigDecimal("9000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .build();

            TransferRequestDto transferRequestDto = new TransferRequestDto(sourceAccountNumber, destinationAccountNumber, transferAmount, "Transfer Orchestration testing", Channel.UPI);

            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            Transaction successTransaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(source)
                    .secondaryAccount(destination)
                    .build();

            TransactionResponseDto responseDto = mock(TransactionResponseDto.class);

            when(transactionFactory.createTransferTransaction(transferRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateTransfer(transferRequestDto)).thenReturn(context);
            when(transactionPersistenceService.markSuccess(transactionId)).thenReturn(successTransaction);
            when(modelMapper.map(successTransaction, TransactionResponseDto.class)).thenReturn(responseDto);
            when(authentication.getName()).thenReturn(source.getCustomer().getUser().getUsername());

            TransactionResponseDto result = transactionServiceImpl.transfer(transferRequestDto,authentication);

            assertSame(source, context.getPrimaryAccount());
            assertSame(destination, context.getSecondaryAccount());
            assertSame(responseDto, result);
            InOrder inOrder = inOrder(
                    technicalValidationService,
                    transactionFactory,
                    transactionPersistenceService,
                    transactionBusinessValidator,
                    accountService,
                    modelMapper
            );
            inOrder.verify(technicalValidationService).validateTransfer(transferRequestDto);
            inOrder.verify(transactionFactory).createTransferTransaction(transferRequestDto);
            inOrder.verify(transactionPersistenceService).createPending(transaction);
            inOrder.verify(transactionBusinessValidator).validateTransfer(transferRequestDto);
            inOrder.verify(transactionPersistenceService).updateAccountAssociation(transactionId, source, destination);
            inOrder.verify(accountService).transfer(source, destination, transferAmount);
            inOrder.verify(transactionPersistenceService).markSuccess(transactionId);
            inOrder.verify(modelMapper).map(successTransaction, TransactionResponseDto.class);
        }
        @Test
        void shouldMarkTransactionFailedAndThrowExceptionWhenBusinessValidationFails() {
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");

            Transaction transaction = mock(Transaction.class);

            TransferRequestDto transferRequestDto = new TransferRequestDto(sourceAccountNumber, destinationAccountNumber, transferAmount, "Transfer Orchestration testing", Channel.UPI);

            RuntimeException validationException = new AccountNotFoundException("Account not found");

            when(transactionFactory.createTransferTransaction(transferRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateTransfer(transferRequestDto)).thenThrow(validationException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.transfer(transferRequestDto,authentication));

            assertSame(exception, validationException);
            verify(technicalValidationService).validateTransfer(transferRequestDto);
            verify(transactionFactory).createTransferTransaction(transferRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateTransfer(transferRequestDto);
            verifyNoInteractions(accountService, modelMapper);
        }
        @Test
        void shouldMarkTransactionFailedAndThrowExceptionWhenUpdateAccountAssociationFails(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");
            Account source = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .balance(new BigDecimal("10000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            Account destination = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .balance(new BigDecimal("9000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .build();

            TransferRequestDto transferRequestDto = new TransferRequestDto(sourceAccountNumber, destinationAccountNumber, transferAmount, "Transfer Orchestration testing", Channel.UPI);

            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(source)
                    .secondaryAccount(destination)
                    .build();

            RuntimeException validationException = new TransactionNotFoundException("Transaction not found");

            when(transactionFactory.createTransferTransaction(transferRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateTransfer(transferRequestDto)).thenReturn(context);
            when(authentication.getName()).thenReturn(source.getCustomer().getUser().getUsername());
            doThrow(validationException).when(transactionPersistenceService).updateAccountAssociation(transactionId, source, destination);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.transfer(transferRequestDto,authentication));

            assertSame(exception, validationException);
            verify(technicalValidationService).validateTransfer(transferRequestDto);
            verify(transactionFactory).createTransferTransaction(transferRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateTransfer(transferRequestDto);
            verify(transactionPersistenceService).updateAccountAssociation(transactionId, source, destination);
            verifyNoInteractions(accountService, modelMapper);
        }
        @Test
        void shouldMarkTransactionFailedAndThrowExceptionWhenMarkSuccessFails(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");
            Account source = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .balance(new BigDecimal("10000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .customer(buildCustomer())
                    .build();
            Account destination = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .balance(new BigDecimal("9000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .build();

            TransferRequestDto transferRequestDto = new TransferRequestDto(sourceAccountNumber, destinationAccountNumber, transferAmount, "Transfer Orchestration testing", Channel.UPI);

            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            TransactionValidationContext context = TransactionValidationContext.builder()
                    .originalTransaction(null)
                    .primaryAccount(source)
                    .secondaryAccount(destination)
                    .build();

            RuntimeException validationException = new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");

            when(transactionFactory.createTransferTransaction(transferRequestDto)).thenReturn(transaction);
            when(transactionPersistenceService.createPending(transaction)).thenReturn(transaction);
            when(transactionBusinessValidator.validateTransfer(transferRequestDto)).thenReturn(context);
            when(transactionPersistenceService.markSuccess(transactionId)).thenThrow(validationException);
            when(authentication.getName()).thenReturn(source.getCustomer().getUser().getUsername());

            RuntimeException exception = assertThrows(RuntimeException.class, () -> transactionServiceImpl.transfer(transferRequestDto,authentication));

            assertSame(exception, validationException);
            verify(technicalValidationService).validateTransfer(transferRequestDto);
            verify(transactionFactory).createTransferTransaction(transferRequestDto);
            verify(transactionPersistenceService).createPending(transaction);
            verify(transactionBusinessValidator).validateTransfer(transferRequestDto);
            verify(transactionPersistenceService).updateAccountAssociation(transactionId, source, destination);
            verify(accountService).transfer(source,destination,transferAmount);
            verify(transactionPersistenceService).markSuccess(transactionId);
            verifyNoInteractions( modelMapper);
        }

        @Test
        void shouldRejectTransferFromAnotherCustomersAccountBeforeAnyValidationOrRecording() {
            TransferRequestDto transferRequestDto = new TransferRequestDto("ACC001", "ACC002", new BigDecimal("1000"), "Transfer ownership test", Channel.MOBILE);
            AccessDeniedException denied = new AccessDeniedException("You are not authorized to transfer from this account");

            when(authentication.getName()).thenReturn("different_customer");
            when(transactionBusinessValidator.authorizeAccountAccess("ACC001", "different_customer", "transfer from this account")).thenThrow(denied);

            AccessDeniedException exception = assertThrows(AccessDeniedException.class, () -> transactionServiceImpl.transfer(transferRequestDto, authentication));

            assertSame(denied, exception);
            verify(technicalValidationService).validateTransfer(transferRequestDto);
            verify(transactionBusinessValidator, never()).validateTransfer(any());
            verifyNoInteractions(transactionFactory, transactionPersistenceService, accountService, modelMapper);
        }
    }

    private Customer buildCustomer(){
        User user = User.builder()
                .username("test")
                .role(Role.ROLE_CUSTOMER)
                .password("test#123")
                .build();

        return Customer.builder()
                .firstName("customerFirst")
                .lastName("customerLast")
                .user(user)
                .email("test.customer@gmail.com")
                .phone("9876543210")
                .build();

    }

}
