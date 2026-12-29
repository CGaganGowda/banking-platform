package com.gagan.bank.service;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.dto.ReversalRequestDto;
import com.gagan.bank.dto.TransactionResponseDto;
import com.gagan.bank.dto.TransactionValidationContext;
import com.gagan.bank.enums.Channel;
import com.gagan.bank.exception.IllegalTransactionStateException;
import com.gagan.bank.exception.InvalidTransactionTypeException;
import com.gagan.bank.factory.CompensationTransactionFactory;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.resolver.OriginalTransactionResolver;
import com.gagan.bank.validation.business.CompensationBusinessValidator;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CompensationServiceImplTest {

    @Mock
    private TechnicalValidationService technicalValidationService;
    @Mock
    private OriginalTransactionResolver originalTransactionResolver;
    @Mock
    private CompensationBusinessValidator compensationBusinessValidator;
    @Mock
    private CompensationTransactionFactory compensationTransactionFactory;
    @Mock
    private TransactionPersistenceService transactionPersistenceService;
    @Mock
    private AccountService accountService;
    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private CompensationServiceImpl compensationServiceImpl;

    @Nested
    class ValidateRefundTests{

        @Test
        void shouldProcessRefundSuccessfully(){
            String originalTransactionNo = "TXN20260831ABC12345";
            RefundRequestDto refundRequestDto = new RefundRequestDto(originalTransactionNo,"Refund Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            Transaction successTransaction = mock(Transaction.class);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            TransactionResponseDto responseDto = mock(TransactionResponseDto.class);

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateRefund(original)).thenReturn(context);
            when(compensationTransactionFactory.createRefund(original, refundRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            when(transactionPersistenceService.markCompensationSuccess(transactionId)).thenReturn(successTransaction);
            when(modelMapper.map(successTransaction,TransactionResponseDto.class)).thenReturn(responseDto);

            TransactionResponseDto result = compensationServiceImpl.refund(refundRequestDto);

            assertSame(result,responseDto);
            verify(transactionPersistenceService, never()).markFailed(anyLong(), any(RuntimeException.class));
            InOrder inOrder = inOrder(
                    technicalValidationService,
                    originalTransactionResolver,
                    compensationBusinessValidator,
                    compensationTransactionFactory,
                    transactionPersistenceService,
                    accountService,
                    modelMapper
            );

            inOrder.verify(technicalValidationService).validateRefund(refundRequestDto);
            inOrder.verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            inOrder.verify(compensationBusinessValidator).validateRefund(original);
            inOrder.verify(compensationTransactionFactory).createRefund(original, refundRequestDto);
            inOrder.verify(transactionPersistenceService).createPending(compensationTransaction);
            inOrder.verify(accountService).refund(context);
            inOrder.verify(transactionPersistenceService).markCompensationSuccess(transactionId);
            inOrder.verify(modelMapper).map(successTransaction,TransactionResponseDto.class);
        }
        @Test
        void shouldThrowExceptionWhenBusinessValidationFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            RefundRequestDto refundRequestDto = new RefundRequestDto(originalTransactionNo,"Refund Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);

            RuntimeException validException = new InvalidTransactionTypeException("Refund transaction cannot be refunded.");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateRefund(original)).thenThrow(validException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.refund(refundRequestDto));

            assertSame(exception,validException);
            verify(technicalValidationService).validateRefund(refundRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateRefund(original);
            verifyNoInteractions(transactionPersistenceService,accountService,modelMapper, compensationTransactionFactory);
        }
        @Test
        void shouldThrowExceptionWhenAccountServiceFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            RefundRequestDto refundRequestDto = new RefundRequestDto(originalTransactionNo,"Refund Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            RuntimeException validException = new RuntimeException("Unknown Error Message");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateRefund(original)).thenReturn(context);
            when(compensationTransactionFactory.createRefund(original, refundRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            doThrow(validException).when(accountService).refund(context);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.refund(refundRequestDto));
            assertSame(exception,validException);
            verify(transactionPersistenceService, never()).markCompensationSuccess(transactionId);
            verify(technicalValidationService).validateRefund(refundRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateRefund(original);
            verify(compensationTransactionFactory).createRefund(original, refundRequestDto);
            verify(transactionPersistenceService).createPending(compensationTransaction);
            verify(accountService).refund(context);
            verify(transactionPersistenceService).markFailed(transactionId, validException);
            verifyNoInteractions(modelMapper);
        }
        @Test
        void shouldThrowExceptionWhenMarkSuccessFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            RefundRequestDto refundRequestDto = new RefundRequestDto(originalTransactionNo,"Refund Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            RuntimeException validException = new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateRefund(original)).thenReturn(context);
            when(compensationTransactionFactory.createRefund(original, refundRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            when(transactionPersistenceService.markCompensationSuccess(transactionId)).thenThrow(validException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.refund(refundRequestDto));

            assertSame(exception,validException);
            verify(technicalValidationService).validateRefund(refundRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateRefund(original);
            verify(compensationTransactionFactory).createRefund(original, refundRequestDto);
            verify(transactionPersistenceService).createPending(compensationTransaction);
            verify(accountService).refund(context);
            verify(transactionPersistenceService).markFailed(transactionId, validException);
            verifyNoInteractions(modelMapper);
        }
    }

    @Nested
    class ValidateReversalTests{

        @Test
        void shouldValidateReversalSuccessfully(){
            String originalTransactionNo = "TXN20260831ABC12345";
            ReversalRequestDto reversalRequestDto = new ReversalRequestDto(originalTransactionNo,"Reversal Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);
            Transaction successTransaction = mock(Transaction.class);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            TransactionResponseDto responseDto = mock(TransactionResponseDto.class);

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateReversal(original)).thenReturn(context);
            when(compensationTransactionFactory.createReversal(original, reversalRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            when(transactionPersistenceService.markCompensationSuccess(transactionId)).thenReturn(successTransaction);
            when(modelMapper.map(successTransaction,TransactionResponseDto.class)).thenReturn(responseDto);

            TransactionResponseDto result = compensationServiceImpl.reversal(reversalRequestDto);

            assertSame(result,responseDto);
            verify(transactionPersistenceService, never()).markFailed(anyLong(), any(RuntimeException.class));
            InOrder inOrder = inOrder(
                    technicalValidationService,
                    originalTransactionResolver,
                    compensationBusinessValidator,
                    compensationTransactionFactory,
                    transactionPersistenceService,
                    accountService,
                    modelMapper
            );

            inOrder.verify(technicalValidationService).validateReversal(reversalRequestDto);
            inOrder.verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            inOrder.verify(compensationBusinessValidator).validateReversal(original);
            inOrder.verify(compensationTransactionFactory).createReversal(original, reversalRequestDto);
            inOrder.verify(transactionPersistenceService).createPending(compensationTransaction);
            inOrder.verify(accountService).reversal(context);
            inOrder.verify(transactionPersistenceService).markCompensationSuccess(transactionId);
            inOrder.verify(modelMapper).map(successTransaction,TransactionResponseDto.class);
        }
        @Test
        void shouldThrowExceptionWhenBusinessValidationFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            ReversalRequestDto reversalRequestDto = new ReversalRequestDto(originalTransactionNo,"Reversal Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);

            RuntimeException validException = new InvalidTransactionTypeException("Reversal transaction cannot be processed again");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateReversal(original)).thenThrow(validException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.reversal(reversalRequestDto));

            assertSame(exception,validException);
            verify(technicalValidationService).validateReversal(reversalRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateReversal(original);
            verifyNoInteractions(transactionPersistenceService,accountService,modelMapper, compensationTransactionFactory);
        }
        @Test
        void shouldThrowExceptionWhenAccountServiceFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            ReversalRequestDto reversalRequestDto = new ReversalRequestDto(originalTransactionNo,"Reversal Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            RuntimeException validException = new RuntimeException("Unknown Error Message");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateReversal(original)).thenReturn(context);
            when(compensationTransactionFactory.createReversal(original, reversalRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            doThrow(validException).when(accountService).reversal(context);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.reversal(reversalRequestDto));
            assertSame(exception,validException);
            verify(transactionPersistenceService, never()).markCompensationSuccess(transactionId);
            verify(technicalValidationService).validateReversal(reversalRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateReversal(original);
            verify(compensationTransactionFactory).createReversal(original, reversalRequestDto);
            verify(transactionPersistenceService).createPending(compensationTransaction);
            verify(accountService).reversal(context);
            verify(transactionPersistenceService).markFailed(transactionId, validException);
            verifyNoInteractions(modelMapper);
        }
        @Test
        void shouldThrowExceptionWhenMarkSuccessFails(){
            String originalTransactionNo = "TXN20260831ABC12345";
            ReversalRequestDto reversalRequestDto = new ReversalRequestDto(originalTransactionNo,"Reversal Orchestration Test", Channel.WEB);
            Transaction original = mock(Transaction.class);
            Transaction compensationTransaction = mock(Transaction.class);
            Long transactionId = 99L;
            Transaction transaction = mock(Transaction.class);
            when(transaction.getTransactionId()).thenReturn(transactionId);

            TransactionValidationContext context = TransactionValidationContext.builder().primaryAccount(null).secondaryAccount(null).originalTransaction(original).build();

            RuntimeException validException = new IllegalTransactionStateException("Cannot mark FAILED transaction as SUCCESS");

            when(originalTransactionResolver.getOriginalTransaction(originalTransactionNo)).thenReturn(original);
            when(compensationBusinessValidator.validateReversal(original)).thenReturn(context);
            when(compensationTransactionFactory.createReversal(original, reversalRequestDto)).thenReturn(compensationTransaction);
            when(transactionPersistenceService.createPending(compensationTransaction)).thenReturn(transaction);
            when(transactionPersistenceService.markCompensationSuccess(transactionId)).thenThrow(validException);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> compensationServiceImpl.reversal(reversalRequestDto));

            assertSame(exception,validException);
            verify(technicalValidationService).validateReversal(reversalRequestDto);
            verify(originalTransactionResolver).getOriginalTransaction(originalTransactionNo);
            verify(compensationBusinessValidator).validateReversal(original);
            verify(compensationTransactionFactory).createReversal(original, reversalRequestDto);
            verify(transactionPersistenceService).createPending(compensationTransaction);
            verify(accountService).reversal(context);
            verify(transactionPersistenceService).markFailed(transactionId, validException);
            verifyNoInteractions(modelMapper);
        }

    }

}
