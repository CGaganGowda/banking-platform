package com.gagan.bank.persistence;

import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.exception.IllegalTransactionStateException;
import com.gagan.bank.exception.TransactionNotFoundException;
import com.gagan.bank.mapper.FailureReasonMapper;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class TransactionPersistenceServiceTest {

    @Mock
    private FailureReasonMapper failureReasonMapper;
    @Mock
    private TransactionRepository transactionRepository;
    @InjectMocks
    private TransactionPersistenceServiceImpl transactionPersistenceService;

    @Test
    void shouldCreatePendingTransactionSuccessfully(){
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.INSUFFICIENT_BALANCE)
                .completedAt(LocalDateTime.now())
                .build();
        when(transactionRepository.save(transaction)).thenReturn(transaction);

        Transaction result = transactionPersistenceService.createPending(transaction);

        assertSame(transaction, result);
        verify(transactionRepository).save(transaction);
        assertNull(result.getFailureReason());
        assertNull(result.getCompletedAt());
        assertEquals(TransactionStatus.PENDING, result.getTransactionStatus());
    }
    @Test
    void shouldPropagateExceptionWhenCreatePendingPersistenceFails(){
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.ACCOUNT_NOT_FOUND)
                .completedAt(LocalDateTime.now())
                .build();
        RuntimeException validationException = new RuntimeException("Database failure");
        when(transactionRepository.save(transaction)).thenThrow(validationException);

        RuntimeException exception = assertThrows(RuntimeException.class,() -> transactionPersistenceService.createPending(transaction));

        assertSame(validationException, exception);
        verify(transactionRepository).save(transaction);
        assertNull(transaction.getFailureReason());
        assertNull(transaction.getCompletedAt());
        assertEquals(TransactionStatus.PENDING, transaction.getTransactionStatus());
    }
    @Test
    void shouldMarkPendingTransactionAsSuccess(){

        Long transactionId = 99L;

        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.PENDING)
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        Transaction result = transactionPersistenceService.markSuccess(transactionId);

        assertSame(transaction, result);
        assertNotNull(result);
        assertEquals(TransactionStatus.SUCCESS, result.getTransactionStatus());
        assertNotNull(result.getCompletedAt());
        assertNull(result.getFailureReason());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldReturnTransactionWhenTransactionIsAlreadyMarkedAsSuccess(){
        Long transactionId = 99L;
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(2))
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        Transaction result = transactionPersistenceService.markSuccess(transactionId);
        assertSame(transaction, result);
        assertNotNull(result);
        assertEquals(TransactionStatus.SUCCESS, result.getTransactionStatus());
        assertNotNull(result.getCompletedAt());
        assertNull(result.getFailureReason());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenMarkingFailedTransactionAsSuccess(){
        Long transactionId = 99L;
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        IllegalTransactionStateException exception = assertThrows(IllegalTransactionStateException.class,() -> transactionPersistenceService.markSuccess(transactionId));
        assertTrue(exception.getMessage().contains("FAILED transaction"));
        assertEquals(TransactionStatus.FAILED, transaction.getTransactionStatus());
        verify(transactionRepository).findById(transactionId);
        assertNull(transaction.getCompletedAt());
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenTransactionIsNotFound(){
        Long transactionId = 99L;
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());
        TransactionNotFoundException exception = assertThrows(TransactionNotFoundException.class,() -> transactionPersistenceService.markSuccess(transactionId));
        assertTrue(exception.getMessage().contains("Transaction not found"));
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldMarkPendingTransactionAsFailed() {
        Long transactionId = 99L;
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.PENDING)
                .build();

        RuntimeException exception = new RuntimeException("Insufficient funds");
        FailureReason failureReason = FailureReason.INSUFFICIENT_BALANCE;

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        when(failureReasonMapper.resolve(exception)).thenReturn(failureReason);

        transactionPersistenceService.markFailed(transactionId, exception);

        assertEquals(TransactionStatus.FAILED, transaction.getTransactionStatus());
        assertNotNull(transaction.getCompletedAt());
        assertEquals(failureReason,transaction.getFailureReason());
        verify(transactionRepository).findById(transactionId);
        verify(failureReasonMapper).resolve(exception);
        verify(transactionRepository, never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenMarkFailedIsCalledOnSuccessTransaction(){
        Long transactionId = 99L;
        String referenceNo="TXN20260901ABC12345";

        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionId(transactionId)
                .referenceNumber(referenceNo)
                .completedAt(LocalDateTime.now().minusMinutes(5))
                .build();

        RuntimeException exception = new RuntimeException("Unknown Error Occurred");

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        assertThrows(IllegalTransactionStateException.class,() -> transactionPersistenceService.markFailed(transactionId, exception));
        assertEquals(TransactionStatus.SUCCESS, transaction.getTransactionStatus());
        assertNotNull(transaction.getCompletedAt());
        verifyNoInteractions(failureReasonMapper);
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldDoNothingWhenMarkFailedIsCalledOnFailedTransaction(){
        Long transactionId = 99L;
        String referenceNo = "TXN20260901ABC12345";
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.UNKNOWN)
                .transactionId(transactionId)
                .referenceNumber(referenceNo)
                .build();

        RuntimeException exception = new RuntimeException("Unknown Error Occurred");

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        assertDoesNotThrow(() -> transactionPersistenceService.markFailed(transactionId, exception));

        assertEquals(TransactionStatus.FAILED, transaction.getTransactionStatus());
        verify(transactionRepository).findById(transactionId);
        verifyNoInteractions(failureReasonMapper);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenTransactionIsNotFoundInMarkFailed(){
        Long transactionId = 99L;

        RuntimeException validationException = new TransactionNotFoundException("Transaction not found with id: "+transactionId);
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

       java.lang.RuntimeException exception = assertThrows(TransactionNotFoundException.class,() -> transactionPersistenceService.markFailed(transactionId, validationException));

        assertTrue(exception.getMessage().contains("Transaction not found"));
        verify(transactionRepository).findById(transactionId);
        verifyNoInteractions(failureReasonMapper);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }

    @Test
    void shouldProcessMarkCompensationSuccessfully(){
        Long transactionId = 99L;
        String referenceNo = "TXN20260901ABC12345";
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.PENDING)
                .transactionId(transactionId)
                .referenceNumber(referenceNo)
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        LocalDateTime before = LocalDateTime.now();
        Transaction result = transactionPersistenceService.markCompensationSuccess(transactionId);
        LocalDateTime after = LocalDateTime.now();

        assertSame(transaction,result);
        assertNotNull(result);
        assertFalse(result.getCompletedAt().isBefore(before));
        assertFalse(result.getCompletedAt().isAfter(after));
        assertNotNull(result.getCompletedAt());
        assertEquals(TransactionStatus.SUCCESS,transaction.getTransactionStatus());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldReturnExistingTransactionWhenCompensationAlreadySuccessful(){
        Long transactionId = 99L;
        String referenceNo = "TXN20260902ABC12345";
        LocalDateTime completed = LocalDateTime.now().minusMinutes(5);
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .referenceNumber(referenceNo)
                .transactionId(transactionId)
                .completedAt(completed)
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        Transaction result = transactionPersistenceService.markCompensationSuccess(transactionId);

        assertSame(transaction,result);
        assertEquals(TransactionStatus.SUCCESS,transaction.getTransactionStatus());
        assertNotNull(transaction.getCompletedAt());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenMarkCompensationSuccessCalledOnFailedTransaction(){
        Long transactionId = 99L;
        String referenceNo = "TXN20260902ABC12345";
        Transaction transaction = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .transactionId(transactionId)
                .referenceNumber(referenceNo)
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        RuntimeException exception = assertThrows(RuntimeException.class,()-> transactionPersistenceService.markCompensationSuccess(transactionId));


        assertTrue(exception.getMessage().contains("Cannot mark FAILED transaction"));
        assertEquals(TransactionStatus.FAILED,transaction.getTransactionStatus());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenCompensationTransactionNotFound(){
        Long transactionId = 99L;

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(TransactionNotFoundException.class,()-> transactionPersistenceService.markCompensationSuccess(transactionId));
        assertTrue(exception.getMessage().contains("Transaction not found"));
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }

    @Test
    void shouldUpdateSourceAndDestinationAccountAssociation(){
        Long transactionId = 99L;
        String sourceNo = "ACC001";
        String destinationNo = "ACC002";
        Transaction transaction = Transaction.builder()
                .transactionId(transactionId)
                .transactionStatus(TransactionStatus.PENDING)
                .build();
        Account source = Account.builder()
                .accountNumber(sourceNo)
                .currency(Currency.INR)
                .balance(new BigDecimal("1000"))
                .build();
        Account destination = Account.builder()
                .accountNumber(destinationNo)
                .currency(Currency.INR)
                .balance(new BigDecimal("2000"))
                .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        transactionPersistenceService.updateAccountAssociation(transactionId,source,destination);

        assertEquals(TransactionStatus.PENDING, transaction.getTransactionStatus());
        assertEquals(source,transaction.getSourceAccount());
        assertEquals(destination,transaction.getDestinationAccount());
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
    @Test
    void shouldThrowExceptionWhenUpdatingAccountAssociationForNonExistingTransaction(){
        Long transactionId = 99L;
        String sourceAccountNo = "ACC001";
        String destinationAccountNo = "ACC002";

        Account source = Account.builder()
                        .accountNumber(sourceAccountNo)
                        .build();
        Account destination = Account.builder()
                        .accountNumber(destinationAccountNo)
                        .build();

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class,()-> transactionPersistenceService.updateAccountAssociation(transactionId,source,destination));

        assertTrue(exception.getMessage().contains("Transaction not found"));
        verify(transactionRepository).findById(transactionId);
        verify(transactionRepository,never()).save(any(Transaction.class));
    }
}
