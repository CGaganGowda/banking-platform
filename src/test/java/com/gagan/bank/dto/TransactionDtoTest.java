package com.gagan.bank.dto;

import com.gagan.bank.enums.Channel;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Set;

public class TransactionDtoTest {

    private Validator validator;

    @BeforeEach
    void setUp(){
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    private <T> Set<ConstraintViolation<T>> validate(T Dto){
        return validator.validate(Dto);
    }

    @Test
    void validateDepositRequestDto_shouldHaveNoViolations() {
        DepositRequestDto depositRequestDto = new DepositRequestDto(
                "123456789012",
                new BigDecimal("1000"),
                "Deposit Request Dto Test",
                Channel.MOBILE);
        assertTrue(validate(depositRequestDto).isEmpty());
    }
    @Test
    void validateDepositAccountNumber_shouldRejectNull(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAccountNumber(null);
        assertHasViolation(depositRequestDto, "accountNumber");
    }
    @Test
    void validateDepositAccountNumber_shouldRejectBlank(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAccountNumber(" ");
        assertHasViolation(depositRequestDto, "accountNumber");
    }
    @Test
    void validateDepositAccountNumber_shouldRejectIncorrectLength(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAccountNumber("1234567890");
        assertHasViolation(depositRequestDto, "accountNumber");
    }
    @Test
    void validateDepositAccountNumber_shouldRejectNonNumericValue(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAccountNumber("123456789ABC");
        assertHasViolation(depositRequestDto, "accountNumber");
    }
    @Test
    void validateDepositAccountNumber_shouldAcceptValidLength(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAccountNumber("123456789012");
        assertNoViolation(depositRequestDto, "accountNumber");
    }
    @Test
    void validateDepositAmount_shouldRejectNull(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(null);
        assertHasViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositAmount_shouldRejectZero(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(BigDecimal.ZERO);
        assertHasViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositAmount_shouldRejectNegative(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("-100.0"));
        assertHasViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositAmount_shouldAcceptValidLengthAndPrecision(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("0123456789.12"));
        assertNoViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositAmount_shouldRejectInvalidLength(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("123456789012345678.12"));
        assertHasViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositAmount_shouldRejectInvalidPrecision(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setAmount(new BigDecimal("1000.1234"));
        assertHasViolation(depositRequestDto, "amount");
    }
    @Test
    void validateDepositRemarks_shouldRejectNull(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setRemarks(null);
        assertHasViolation(depositRequestDto, "remarks");
    }
    @Test
    void validateDepositRemarks_shouldRejectBlank(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setRemarks(" ");
        assertHasViolation(depositRequestDto, "remarks");
    }
    @Test
    void validateDepositRemarks_shouldRejectInvalidLength(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setRemarks("g".repeat(256));
        assertHasViolation(depositRequestDto, "remarks");
    }
    @Test
    void validateDepositRemarks_shouldAcceptValidLength(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setRemarks("g".repeat(255));
        assertNoViolation(depositRequestDto, "remarks");
    }
    @Test
    void validateDepositChannel_shouldRejectNull(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setChannel(null);
        assertHasViolation(depositRequestDto, "channel");
    }
    @Test
    void validateDepositChannel_shouldAcceptValidValue(){
        DepositRequestDto depositRequestDto = new DepositRequestDto();
        depositRequestDto.setChannel(Channel.UPI);
        assertNoViolation(depositRequestDto, "channel");
    }


    @Test
    void validateWithdrawalRequestDto_shouldHaveNoViolations() {
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto(
                "123456789012",
                new BigDecimal("1000"),
                "Withdrawal Request Dto Test",
                Channel.UPI);
        assertTrue(validate(withdrawalRequestDto).isEmpty());
    }
    @Test
    void validateWithdrawalAccountNumber_shouldRejectNull(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAccountNumber(null);
        assertHasViolation(withdrawalRequestDto, "accountNumber");
    }
    @Test
    void validateWithdrawalAccountNumber_shouldRejectBlank(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAccountNumber(" ");
        assertHasViolation(withdrawalRequestDto, "accountNumber");
    }
    @Test
    void validateWithdrawalAccountNumber_shouldRejectIncorrectLength(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAccountNumber("1234567890");
        assertHasViolation(withdrawalRequestDto, "accountNumber");
    }
    @Test
    void validateWithdrawalAccountNumber_shouldRejectNonNumericValue(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAccountNumber("123456789ABC");
        assertHasViolation(withdrawalRequestDto, "accountNumber");
    }
    @Test
    void validateWithdrawalAccountNumber_shouldAcceptValidLength(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAccountNumber("123456789012");
        assertNoViolation(withdrawalRequestDto, "accountNumber");
    }
    @Test
    void validateWithdrawalAmount_shouldRejectNull(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(null);
        assertHasViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalAmount_shouldRejectZero(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(BigDecimal.ZERO);
        assertHasViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalAmount_shouldRejectNegative(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("-100.0"));
        assertHasViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalAmount_shouldAcceptValidLengthAndPrecision(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("0123456789.12"));
        assertNoViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalAmount_shouldRejectInvalidLength(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("123456789012345678.12"));
        assertHasViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalAmount_shouldRejectInvalidPrecision(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setAmount(new BigDecimal("1000.1234"));
        assertHasViolation(withdrawalRequestDto, "amount");
    }
    @Test
    void validateWithdrawalRemarks_shouldRejectNull(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setRemarks(null);
        assertHasViolation(withdrawalRequestDto, "remarks");
    }
    @Test
    void validateWithdrawalRemarks_shouldRejectBlank(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setRemarks(" ");
        assertHasViolation(withdrawalRequestDto, "remarks");
    }
    @Test
    void validateWithdrawalRemarks_shouldRejectInvalidLength(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setRemarks("g".repeat(256));
        assertHasViolation(withdrawalRequestDto, "remarks");
    }
    @Test
    void validateWithdrawalRemarks_shouldAcceptValidLength(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setRemarks("g".repeat(255));
        assertNoViolation(withdrawalRequestDto, "remarks");
    }
    @Test
    void validateWithdrawalChannel_shouldRejectNull(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setChannel(null);
        assertHasViolation(withdrawalRequestDto, "channel");
    }
    @Test
    void validateWithdrawalChannel_shouldAcceptValidValue(){
        WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
        withdrawalRequestDto.setChannel(Channel.UPI);
        assertNoViolation(withdrawalRequestDto, "channel");
    }


    @Test
    void validateTransferRequestDto_shouldHaveNoViolations() {
        TransferRequestDto transferRequestDto = new TransferRequestDto(
                "123456789012",
                "098765432121",
                new BigDecimal("100.12"),
                "Transfer Request Dto Test",
                Channel.ATM
        );
        assertTrue(validate(transferRequestDto).isEmpty());
    }
    @Test
    void validateTransferSourceAccount_shouldRejectNull(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo(null);
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferSourceAccount_shouldRejectEmptyString(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("");
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferSourceAccount_shouldRejectBlankString(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo(" ");
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }

    @Test
    void validateTransferSourceAccount_shouldRejectInvalidLength_11(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("12345678901");
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferSourceAccount_shouldRejectInvalidLength_13(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("1234567890123");
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferSourceAccount_shouldRejectAlphabeticValues(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("1234567890AB");
        assertHasViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferSourceAccount_shouldAcceptValidLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setSourceAccountNo("123456789012");
        assertNoViolation(transferRequestDto, "sourceAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldRejectNull(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo(null);
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldRejectEmptyString(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo("");
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldRejectBlankString(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo(" ");
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }

    @Test
    void validateTransferDestinationAccount_shouldRejectInvalidLength_11(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo("12345678901");
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldRejectInvalidLength_13(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo("1234567890123");
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldRejectAlphabeticValues(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo("1234567890AB");
        assertHasViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferDestinationAccount_shouldAcceptValidLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setDestinationAccountNo("123456789012");
        assertNoViolation(transferRequestDto, "destinationAccountNo");
    }
    @Test
    void validateTransferAmount_shouldRejectNull(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(null);
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldRejectNegativeValue(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("-1.0"));
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldRejectZero(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(BigDecimal.ZERO);
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldRejectInvalidPrecisionLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("0.009"));
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldAcceptValidLengthAndValidValue(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("0.01"));
        assertNoViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldAcceptValidLengthAndValidValue_1(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("0.02"));
        assertNoViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldAcceptValidLengthAndValidValue_2(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("100.00"));
        assertNoViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldAcceptValidLengthAndValidPrecisionValue(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("1234567890"));
        assertNoViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldRejectInvalidLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("12345678901234.0012"));
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferAmount_shouldRejectInvalidPrecisionLengthWithValidValue(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setAmount(new BigDecimal("100.123"));
        assertHasViolation(transferRequestDto, "amount");
    }
    @Test
    void validateTransferRemarks_shouldRejectNull(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks(null);
        assertHasViolation(transferRequestDto, "remarks");
    }
    @Test
    void validateTransferRemarks_shouldRejectBlank(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks(" ");
        assertHasViolation(transferRequestDto, "remarks");
    }
    @Test
    void validateTransferRemarks_shouldRejectEmptyString(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks("");
        assertHasViolation(transferRequestDto, "remarks");
    }
    @Test
    void validateTransferRemarks_shouldRejectInvalidLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks("g".repeat(256));
        assertHasViolation(transferRequestDto, "remarks");
    }
    @Test
    void validateTransferRemarks_shouldAcceptValidLength(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setRemarks("g".repeat(255));
        assertNoViolation(transferRequestDto, "remarks");
    }
    @Test
    void validateTransferChannel_shouldRejectNull(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setChannel(null);
        assertHasViolation(transferRequestDto, "channel");
    }
    @Test
    void validateTransferChannel_shouldAcceptValidValue(){
        TransferRequestDto transferRequestDto = new TransferRequestDto();
        transferRequestDto.setChannel(Channel.UPI);
        assertNoViolation(transferRequestDto, "channel");
    }



    @Test
    void validateReversalRequestDto_shouldHaveNoViolations(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto(
                "TXN20260823ABC12345",
                "Reversal Request Dto Test",
                Channel.BRANCH);
        assertTrue(validate(reversalRequestDto).isEmpty());
    }
    @Test
    void validateReversalOriginalTransactionNo_shouldRejectNull(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setOriginalTransactionNo(null);
        assertHasViolation(reversalRequestDto, "originalTransactionNo");
    }
    @Test
    void validateReversalOriginalTransactionNo_shouldRejectBlank(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setOriginalTransactionNo("");
        assertHasViolation(reversalRequestDto, "originalTransactionNo");
    }
    @Test
    void validateReversalOriginalTransactionNo_shouldRejectSpace(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setOriginalTransactionNo(" ");
        assertHasViolation(reversalRequestDto, "originalTransactionNo");
    }
    @Test
    void validateReversalOriginalTransactionNo_shouldAcceptValidValue(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setOriginalTransactionNo("TXN20260824ABC12345");
        assertNoViolation(reversalRequestDto, "originalTransactionNo");
    }
    @Test
    void validateReversalRemarks_shouldRejectNull(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks(null);
        assertHasViolation(reversalRequestDto, "remarks");
    }
    @Test
    void validateReversalRemarks_shouldRejectBlank(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks(" ");
        assertHasViolation(reversalRequestDto, "remarks");
    }
    @Test
    void validateReversalRemarks_shouldRejectEmptyString(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks("");
        assertHasViolation(reversalRequestDto, "remarks");
    }
    @Test
    void validateReversalRemarks_shouldRejectInvalidLength(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks("g".repeat(256));
        assertHasViolation(reversalRequestDto, "remarks");
    }
    @Test
    void validateReversalRemarks_shouldAcceptValidLength(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setRemarks("g".repeat(255));
        assertNoViolation(reversalRequestDto, "remarks");
    }
    @Test
    void validateReversalChannel_shouldRejectNull(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setChannel(null);
        assertHasViolation(reversalRequestDto, "channel");
    }
    @Test
    void validateReversalChannel_shouldAcceptValidValue(){
        ReversalRequestDto reversalRequestDto = new ReversalRequestDto();
        reversalRequestDto.setChannel(Channel.UPI);
        assertNoViolation(reversalRequestDto, "channel");
    }


    @Test
    void validateRefundRequestDto_shouldHaveNoViolations(){
        RefundRequestDto refundRequestDto = new RefundRequestDto(
                "TXN20260823ABC12345",
                "Refund Request Dto Test",
                Channel.BRANCH);
        assertTrue(validate(refundRequestDto).isEmpty());
    }
    @Test
    void validateRefundOriginalTransactionNo_shouldRejectNull(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setOriginalTransactionNo(null);
        assertHasViolation(refundRequestDto, "originalTransactionNo");
    }
    @Test
    void validateRefundOriginalTransactionNo_shouldRejectBlank(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setOriginalTransactionNo("");
        assertHasViolation(refundRequestDto, "originalTransactionNo");
    }
    @Test
    void validateRefundOriginalTransactionNo_shouldRejectSpace(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setOriginalTransactionNo(" ");
        assertHasViolation(refundRequestDto, "originalTransactionNo");
    }
    @Test
    void validateRefundOriginalTransactionNo_shouldAcceptValidValue(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setOriginalTransactionNo("TXN20260824ABC12345");
        assertNoViolation(refundRequestDto, "originalTransactionNo");
    }
    @Test
    void validateRefundRemarks_shouldRejectNull(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks(null);
        assertHasViolation(refundRequestDto, "remarks");
    }
    @Test
    void validateRefundRemarks_shouldRejectBlank(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks(" ");
        assertHasViolation(refundRequestDto, "remarks");
    }
    @Test
    void validateRefundRemarks_shouldRejectEmptyString(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks("");
        assertHasViolation(refundRequestDto, "remarks");
    }
    @Test
    void validateRefundRemarks_shouldRejectInvalidLength(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks("g".repeat(256));
        assertHasViolation(refundRequestDto, "remarks");
    }
    @Test
    void validateRefundRemarks_shouldAcceptValidLength(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setRemarks("g".repeat(255));
        assertNoViolation(refundRequestDto, "remarks");
    }
    @Test
    void validateRefundChannel_shouldRejectNull(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setChannel(null);
        assertHasViolation(refundRequestDto, "channel");
    }
    @Test
    void validateRefundChannel_shouldAcceptValidValue(){
        RefundRequestDto refundRequestDto = new RefundRequestDto();
        refundRequestDto.setChannel(Channel.UPI);
        assertNoViolation(refundRequestDto, "channel");
    }

    private <T> void assertHasViolation(T dto, String property) {
        Set<ConstraintViolation<T>> violations = validate(dto);

        assertTrue(violations.stream()
                        .anyMatch(v -> v.getPropertyPath().
                                toString().
                                equals(property)),
                "Expected validation violation for property: " + property);
    }

    private <T> void assertNoViolation(T dto, String property) {
        Set<ConstraintViolation<T>> violations = validate(dto);

        assertTrue(
                violations.stream()
                        .noneMatch(v ->
                                v.getPropertyPath()
                                        .toString()
                                        .equals(property)),
                "Did not expect validation violation for property: " + property);
    }
}
