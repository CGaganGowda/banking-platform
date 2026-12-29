package com.gagan.bank.validation.technical;

import com.gagan.bank.dto.*;
import com.gagan.bank.exception.InvalidReferenceNumberException;
import com.gagan.bank.validation.technical.transaction.TransactionTechnicalValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class TechnicalValidationServiceTest {

    @Mock
    private TransactionTechnicalValidator transactionTechnicalValidator;

    @InjectMocks
    private TechnicalValidationService technicalValidationService;

    @Test
    void validateDeposit_shouldDelegateToTechnicalValidator() {
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        technicalValidationService.validateDeposit(depositRequestDto);
        verify(transactionTechnicalValidator).validateDeposit(depositRequestDto);
    }

    @Test
    void validateWithdraw_shouldDelegateToTechnicalValidator() {
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        technicalValidationService.validateWithdrawal(withdrawalRequestDto);
        verify(transactionTechnicalValidator).validWithdrawal(withdrawalRequestDto);
    }

    @Test
    void validateTransfer_shouldDelegateToTechnicalValidator() {
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        technicalValidationService.validateTransfer(transferRequestDto);
        verify(transactionTechnicalValidator).validateTransfer(transferRequestDto);
    }

    @Test
    void validateRefund_shouldDelegateToTechnicalValidator() {
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setOriginalTransactionNo("TXN20260821ABC12345");
        technicalValidationService.validateRefund(refundRequestDto);
        verify(transactionTechnicalValidator).validateRefund(refundRequestDto);
    }

    @Test
    void validateReversal_shouldDelegateToTechnicalValidator() {
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setOriginalTransactionNo("TXN20260821ABC12345");
        technicalValidationService.validateReversal(reversalRequestDto);
        verify(transactionTechnicalValidator).validateReversal(reversalRequestDto);
    }

    @Test
    void validateReferenceNo_shouldAcceptValidReference(){
        String referenceNo = "TXN20260821ABC12345";
        assertDoesNotThrow(() -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectInvalidPrefix(){
        String referenceNo = "ABC20260821TXN12345";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectInvalidDate(){
        String referenceNo = "TXN20261331ABC12345";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectInvalidDateFormat(){
        String referenceNo = "TXN21082026ABC12345";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectSmallLetter(){
        String referenceNo = "TXN20260821abc12345";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectSpecialCharacter(){
        String referenceNo = "TXN20260821ABC$1234";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectIncorrectSuffixLength(){
        String referenceNo = "TXN20260821ABC1234567";
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(referenceNo));
    }

    @Test
    void validateReferenceNo_shouldRejectBlankReferenceNo(){
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(""));
    }

    @Test
    void validateReferenceNo_shouldRejectNullReferenceNo(){
        assertThrows(InvalidReferenceNumberException.class, () -> technicalValidationService.validateReferenceNo(null));
    }
}