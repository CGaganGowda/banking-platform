package com.gagan.bank.validation.technical.transaction;

import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.*;
import com.gagan.bank.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
public class TransactionTechnicalValidatorTest {


    private TransactionProperties transactionProperties;
    private TransactionTechnicalValidator transactionTechnicalValidator;

    @BeforeEach
    void setUp() {
        transactionProperties = new TransactionProperties();
        transactionTechnicalValidator = new TransactionTechnicalValidator(transactionProperties);
        transactionProperties.getDeposit().setMaxAmount(new BigDecimal("100000"));
        transactionProperties.getWithdrawal().setMaxAmount(new BigDecimal("50000"));
        transactionProperties.getTransfer().setMaxAmount(new BigDecimal("200000"));
    }

    @Test
    void validateMaximumDeposit_shouldAcceptAmountBelowMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumDeposit(new BigDecimal("99999")));
    }
    @Test
    void validateMaximumDeposit_shouldAcceptAmountEqualToMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumDeposit(new BigDecimal("100000")));
    }
    @Test
    void validateMaximumDeposit_shouldRejectAmountAboveMaximum(){
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateMaximumDeposit(new BigDecimal("100001")));
    }
    @Test
    void validateMaximumWithdrawal_shouldAcceptAmountBelowMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumWithdraw(new BigDecimal("49999")));
    }
    @Test
    void validateMaximumWithdrawal_shouldAcceptAmountEqualToMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumWithdraw(new BigDecimal("50000")));
    }
    @Test
    void validateMaximumWithdrawal_shouldRejectAmountAboveMaximum(){
        assertThrows(InvalidRequestException.class, ()->  transactionTechnicalValidator.validateMaximumWithdraw(new BigDecimal("500001")));
    }
    @Test
    void validateMaximumTransfer_shouldAcceptAmountBelowMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumTransfer(new BigDecimal("199999")));
    }
    @Test
    void validateMaximumTransfer_shouldAcceptAmountEqualToMaximum(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateMaximumTransfer(new BigDecimal("200000")));
    }
    @Test
    void validateMaximumTransfer_shouldRejectAmountAboveMaximum(){
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateMaximumTransfer(new BigDecimal("200001")));
    }
    @Test
    void validateRemarks_shouldAcceptNullRemarks(){
        transactionProperties.getRemarks().setMaxLength(255);
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateRemarks(null));
    }
    @Test
    void validateRemarks_shouldAcceptRemarksBelowMaximumLength(){
        transactionProperties.getRemarks().setMaxLength(255);
        String remarks = "Payment of Lunch on Day 2";
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateRemarks(remarks));
    }
    @Test
    void validateRemarks_shouldAcceptRemarksEqualToMaximumLength(){
        transactionProperties.getRemarks().setMaxLength(10);
        String remarks = "1234567890";
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateRemarks(remarks));
    }
    @Test
    void validateRemarks_shouldRejectRemarksAboveMaximumLength(){
        transactionProperties.getRemarks().setMaxLength(10);
        String remarks = "123456789012";
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateRemarks(remarks));
    }
    @Test
    void validateTransferAccounts_shouldAcceptDifferentAccounts(){
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateTransferAccounts("ACC01","ACC02"));
    }
    @Test
    void validateTransferAccounts_shouldRejectSameAccounts(){
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateTransferAccounts("ACC01","ACC01"));
    }

    @Test
    void validateDeposit_shouldAcceptValidRequest(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("10000"));
        depositRequestDto.setRemarks("Monthly Savings");
        transactionProperties.getRemarks().setMaxLength(255);

        assertDoesNotThrow(() -> transactionTechnicalValidator.validateDeposit(depositRequestDto));
    }
    @Test
    void validateDeposit_shouldRejectAmountAboveMaximum(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("100001"));

        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateDeposit(depositRequestDto));
    }

    @Test
    void validateWithdrawal_shouldAcceptValidRequest(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("20000"));
        withdrawalRequestDto.setRemarks("Emergency Amount");
        transactionProperties.getRemarks().setMaxLength(255);
        assertDoesNotThrow(() -> transactionTechnicalValidator.validWithdrawal(withdrawalRequestDto));
    }
    @Test
    void validateWithdrawal_shouldRejectAmountAboveMaximum(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("200001"));
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validWithdrawal(withdrawalRequestDto));
    }

    @Test
    void validateTransfer_shouldAcceptValidRequest(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks("Tour Ticket amount");
        transferRequestDto.setAmount(new BigDecimal("20000"));
        transferRequestDto.setSourceAccountNo("ACC01");
        transferRequestDto.setDestinationAccountNo("ACC02");
        transactionProperties.getRemarks().setMaxLength(255);
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateTransfer(transferRequestDto));
    }
    @Test
    void validateTransfer_shouldRejectAmountAboveMaximum(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("200001"));
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateTransfer(transferRequestDto));
    }
    @Test
    void validateTransfer_shouldRejectBothAreSameAccounts(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("ACC01");
        transferRequestDto.setDestinationAccountNo("ACC01");
        transferRequestDto.setAmount(new BigDecimal("2000"));
        assertThrows(InvalidRequestException.class, () -> transactionTechnicalValidator.validateTransfer(transferRequestDto));
    }

    @Test
    void validateRefund_shouldAcceptValidRequest(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks("Refund amount");

        transactionProperties.getRemarks().setMaxLength(255);
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateRefund(refundRequestDto));
    }

    @Test
    void validateReversal_shouldAcceptValidRequest(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks("Reversal amount");
        transactionProperties.getRemarks().setMaxLength(255);
        assertDoesNotThrow(() -> transactionTechnicalValidator.validateReversal(reversalRequestDto));
    }


}
