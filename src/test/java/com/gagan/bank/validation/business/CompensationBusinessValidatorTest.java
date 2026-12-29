package com.gagan.bank.validation.business;

import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.TransactionValidationContext;
import com.gagan.bank.enums.*;
import com.gagan.bank.exception.DuplicateTransactionException;
import com.gagan.bank.exception.IllegalTransactionStateException;
import com.gagan.bank.exception.InvalidTransactionTypeException;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.TransactionRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CompensationBusinessValidatorTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private TransactionProperties transactionProperties;
    @Mock
    private TransactionBusinessValidator transactionBusinessValidator;
    @InjectMocks
    private CompensationBusinessValidator compensationBusinessValidator;


    @Nested
    class ValidateRefundTest{

        @Test
        void shouldThrowIllegalTransactionStateExceptionWhenTransactionStatusIsNotSuccess(){

            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.FAILED)
                    .transactionType(TransactionType.DEPOSIT)
                    .build();

            IllegalTransactionStateException exception = assertThrows(IllegalTransactionStateException.class, () -> compensationBusinessValidator.validateRefund(transaction));

            assertTrue(exception.getMessage().contains("Invalid Transaction Status"));
            verifyNoInteractions(transactionRepository, transactionBusinessValidator, transactionProperties);
        }
        @Test
        void shouldThrowInvalidTransactionTypeExceptionWhenOriginalTransactionTypeIsRefund(){

            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.REFUND)
                    .build();

            InvalidTransactionTypeException exception = assertThrows(InvalidTransactionTypeException.class, () -> compensationBusinessValidator.validateRefund(transaction));

            assertTrue(exception.getMessage().contains("Refund transaction cannot be refunded"));
            verifyNoInteractions(transactionRepository, transactionBusinessValidator, transactionProperties);

        }
        @Test
        void shouldThrowDuplicateTransactionExceptionWhenRefundAlreadyExists(){
            Transaction transaction = Transaction.builder()
                    .transactionType(TransactionType.DEPOSIT)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS)).thenReturn(Boolean.TRUE);

            DuplicateTransactionException exception = assertThrows(DuplicateTransactionException.class, () -> compensationBusinessValidator.validateRefund(transaction));
            assertTrue(exception.getMessage().contains("Transaction has already been refunded"));
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS);
            verifyNoInteractions(transactionProperties, transactionBusinessValidator);
        }
        @Test
        void shouldValidateDepositRefundSuccessfully(){
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");
            BigDecimal minBalance = new BigDecimal("1000");
            Account destinationAccount = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();
            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.DEPOSIT)
                    .amount(depositAmount)
                    .destinationAccount(destinationAccount)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionProperties.getWithdrawalMinBalance(destinationAccount.getAccountType())).thenReturn(minBalance);

            TransactionValidationContext context = compensationBusinessValidator.validateRefund(transaction);
            assertNotNull(context);
            assertNull(context.getSecondaryAccount());
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(destinationAccount,context.getPrimaryAccount());
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS);
            verify(transactionBusinessValidator).validateAccountEligibility(destinationAccount);
            verify(transactionBusinessValidator).validateSufficientBalance(destinationAccount,transaction.getAmount());
            verify(transactionBusinessValidator).validateMinimumBalance(destinationAccount,transaction.getAmount(),minBalance);
        }
        @Test
        void shouldValidateWithdrawalRefundSuccessfully(){
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("1000");
            Account sourceAccount = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();
            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.WITHDRAWAL)
                    .amount(withdrawalAmount)
                    .sourceAccount(sourceAccount)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);

            TransactionValidationContext context =  compensationBusinessValidator.validateRefund(transaction);
            assertNotNull(context);
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(sourceAccount,context.getSecondaryAccount());
            assertNull(context.getPrimaryAccount());

            verify(transactionBusinessValidator).validateAccountEligibility(sourceAccount);
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS);
        }
        @Test
        void shouldValidateTransferRefundSuccessfully(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");
            BigDecimal minBalance = new BigDecimal("500");

            Account source = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .currency(Currency.INR)
                    .balance(new BigDecimal("4000"))
                    .build();
            Account destination = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();

            Transaction transaction = Transaction.builder()
                    .sourceAccount(source)
                    .destinationAccount(destination)
                    .transactionType(TransactionType.TRANSFER)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .amount(transferAmount)
                    .build();
            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionProperties.getTransferMinBalance(destination.getAccountType())).thenReturn(minBalance);

            TransactionValidationContext context = compensationBusinessValidator.validateRefund(transaction);
            assertNotNull(context);
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(source,context.getSecondaryAccount());
            assertSame(destination,context.getPrimaryAccount());
            verify(transactionBusinessValidator).validateAccountEligibility(destination);
            verify(transactionBusinessValidator).validateAccountEligibility(source);
            verify(transactionBusinessValidator).validateMinimumBalance(destination,transaction.getAmount(),minBalance);
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS);
            verify(transactionBusinessValidator).validateSufficientBalance(destination,transaction.getAmount());
        }
    }

    @Nested
    class ValidateReversalTests{

        @Test
        void shouldThrowIllegalTransactionStateExceptionWhenTransactionStatusIsNotSuccess(){

            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.FAILED)
                    .transactionType(TransactionType.WITHDRAWAL)
                    .build();

            IllegalTransactionStateException exception = assertThrows(IllegalTransactionStateException.class, () -> compensationBusinessValidator.validateReversal(transaction));

            assertTrue(exception.getMessage().contains("Invalid Transaction Status"));
            verifyNoInteractions(transactionRepository, transactionBusinessValidator, transactionProperties);
        }
        @Test
        void shouldThrowInvalidTransactionTypeExceptionWhenOriginalTransactionTypeIsReversal(){

            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.REVERSAL)
                    .build();

            InvalidTransactionTypeException exception = assertThrows(InvalidTransactionTypeException.class, () -> compensationBusinessValidator.validateReversal(transaction));

            assertTrue(exception.getMessage().contains("Reversal transaction cannot be processed again"));
            verifyNoInteractions(transactionRepository, transactionBusinessValidator, transactionProperties);
        }
        @Test
        void shouldThrowInvalidTransactionTypeExceptionWhenOriginalTransactionTypeIsRefund(){
            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.REFUND)
                    .build();

            InvalidTransactionTypeException exception = assertThrows(InvalidTransactionTypeException.class, () -> compensationBusinessValidator.validateReversal(transaction));

            assertTrue(exception.getMessage().contains("Refund transaction cannot be reversed"));
            verifyNoInteractions(transactionRepository, transactionBusinessValidator, transactionProperties);
        }

        @Test
        void shouldThrowDuplicateTransactionExceptionWhenReversalAlreadyExists(){
            Transaction transaction = Transaction.builder()
                    .transactionType(TransactionType.WITHDRAWAL)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS)).thenReturn(Boolean.TRUE);

            DuplicateTransactionException exception = assertThrows(DuplicateTransactionException.class, () -> compensationBusinessValidator.validateReversal(transaction));
            assertTrue(exception.getMessage().contains("Transaction has already been reversed"));
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS);
            verifyNoInteractions(transactionProperties, transactionBusinessValidator);
        }
        @Test
        void shouldValidateDepositReversalSuccessfully(){
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000");
            BigDecimal minBalance = new BigDecimal("1000");
            Account destinationAccount = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();
            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.DEPOSIT)
                    .amount(depositAmount)
                    .destinationAccount(destinationAccount)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionProperties.getWithdrawalMinBalance(destinationAccount.getAccountType())).thenReturn(minBalance);

            TransactionValidationContext context = compensationBusinessValidator.validateReversal(transaction);
            assertNotNull(context);
            assertNull(context.getSecondaryAccount());
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(destinationAccount,context.getPrimaryAccount());
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS);
            verify(transactionBusinessValidator).validateAccountEligibility(destinationAccount);
            verify(transactionBusinessValidator).validateSufficientBalance(destinationAccount,transaction.getAmount());
            verify(transactionBusinessValidator).validateMinimumBalance(destinationAccount,transaction.getAmount(),minBalance);
        }

        @Test
        void shouldValidateWithdrawalReversalSuccessfully(){
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("1000");
            Account sourceAccount = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();
            Transaction transaction = Transaction.builder()
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .transactionType(TransactionType.WITHDRAWAL)
                    .amount(withdrawalAmount)
                    .sourceAccount(sourceAccount)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);

            TransactionValidationContext context =  compensationBusinessValidator.validateReversal(transaction);
            assertNotNull(context);
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(sourceAccount,context.getSecondaryAccount());
            assertNull(context.getPrimaryAccount());

            verify(transactionBusinessValidator).validateAccountEligibility(sourceAccount);
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS);
        }
        @Test
        void shouldValidateTransferRefundSuccessfully(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000");
            BigDecimal minBalance = new BigDecimal("500");

            Account source = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .currency(Currency.INR)
                    .balance(new BigDecimal("4000"))
                    .build();
            Account destination = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .currency(Currency.INR)
                    .build();

            Transaction transaction = Transaction.builder()
                    .sourceAccount(source)
                    .destinationAccount(destination)
                    .transactionType(TransactionType.TRANSFER)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .amount(transferAmount)
                    .build();
            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionProperties.getTransferMinBalance(destination.getAccountType())).thenReturn(minBalance);

            TransactionValidationContext context = compensationBusinessValidator.validateReversal(transaction);
            assertNotNull(context);
            assertSame(transaction,context.getOriginalTransaction());
            assertSame(source,context.getSecondaryAccount());
            assertSame(destination,context.getPrimaryAccount());
            verify(transactionBusinessValidator).validateAccountEligibility(destination);
            verify(transactionBusinessValidator).validateAccountEligibility(source);
            verify(transactionBusinessValidator).validateMinimumBalance(destination,transaction.getAmount(),minBalance);
            verify(transactionRepository).existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS);
            verify(transactionBusinessValidator).validateSufficientBalance(destination,transaction.getAmount());
        }

    }

    @Nested
    class SingleCompensationGuardTest {

        private final List<TransactionType> compensationTypes = List.of(TransactionType.REFUND, TransactionType.REVERSAL);
        private final List<TransactionStatus> activeStatuses = List.of(TransactionStatus.SUCCESS, TransactionStatus.PENDING);

        @Test
        void shouldRejectRefundWhenTransactionWasAlreadyReversedOrCompensationIsInProgress() {
            Transaction transaction = Transaction.builder()
                    .transactionType(TransactionType.DEPOSIT)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REFUND, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(transaction, compensationTypes, activeStatuses)).thenReturn(Boolean.TRUE);

            DuplicateTransactionException exception = assertThrows(DuplicateTransactionException.class, () -> compensationBusinessValidator.validateRefund(transaction));

            assertTrue(exception.getMessage().contains("refund or reversal"));
            verifyNoInteractions(transactionProperties, transactionBusinessValidator);
        }

        @Test
        void shouldRejectReversalWhenTransactionWasAlreadyRefundedOrCompensationIsInProgress() {
            Transaction transaction = Transaction.builder()
                    .transactionType(TransactionType.WITHDRAWAL)
                    .transactionStatus(TransactionStatus.SUCCESS)
                    .build();

            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(transaction, TransactionType.REVERSAL, TransactionStatus.SUCCESS)).thenReturn(Boolean.FALSE);
            when(transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(transaction, compensationTypes, activeStatuses)).thenReturn(Boolean.TRUE);

            DuplicateTransactionException exception = assertThrows(DuplicateTransactionException.class, () -> compensationBusinessValidator.validateReversal(transaction));

            assertTrue(exception.getMessage().contains("refund or reversal"));
            verifyNoInteractions(transactionProperties, transactionBusinessValidator);
        }
    }

}
