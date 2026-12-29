package com.gagan.bank.validation.technical;

import com.gagan.bank.dto.*;
import com.gagan.bank.exception.InvalidReferenceNumberException;
import com.gagan.bank.validation.technical.transaction.TransactionTechnicalValidator;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;


@AllArgsConstructor
@Service
public class TechnicalValidationService {

    private final TransactionTechnicalValidator transactionTechnicalValidator;
    private static final Pattern REFERENCE_PATTERN =
            Pattern.compile("^TXN\\d{8}[A-Z0-9]{8}$");
    private static final int DATE_START_INDEX = 3;
    private static final int DATE_END_INDEX = 11;

    public void validateDeposit(DepositRequestDto depositRequestDto){
        transactionTechnicalValidator.validateDeposit(depositRequestDto);
    }

    public void validateWithdrawal(WithdrawalRequestDto withdrawalRequestDto){
        transactionTechnicalValidator.validWithdrawal(withdrawalRequestDto);
    }

    public void validateTransfer(TransferRequestDto transferRequestDto){
        transactionTechnicalValidator.validateTransfer(transferRequestDto);
    }

    public void validateRefund(RefundRequestDto refundRequestDto){
        transactionTechnicalValidator.validateRefund(refundRequestDto);
        validateReferenceNo(refundRequestDto.getOriginalTransactionNo());
    }

    public void validateReversal(ReversalRequestDto reversalRequestDto){
        transactionTechnicalValidator.validateReversal(reversalRequestDto);
        validateReferenceNo(reversalRequestDto.getOriginalTransactionNo());
    }

    public void validateReferenceNo(String referenceNo){

        if(referenceNo == null || referenceNo.isBlank()){
            throw new InvalidReferenceNumberException("Invalid reference no");
        }

        if(!REFERENCE_PATTERN.matcher(referenceNo).matches()){
            throw new InvalidReferenceNumberException("Invalid transaction reference number");
        }

        String date = referenceNo.substring(DATE_START_INDEX, DATE_END_INDEX);

        try {
            LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException ex) {
            throw new InvalidReferenceNumberException("Invalid reference number.");
        }
    }
}
