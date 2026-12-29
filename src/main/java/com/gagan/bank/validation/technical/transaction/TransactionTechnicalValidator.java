package com.gagan.bank.validation.technical.transaction;

import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.*;
import com.gagan.bank.exception.InvalidRequestException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@AllArgsConstructor
@Component
public class TransactionTechnicalValidator {

    private final TransactionProperties transactionProperties;

    public void validateDeposit(DepositRequestDto depositRequestDto){
        validateMaximumDeposit(depositRequestDto.getAmount());
        validateRemarks(depositRequestDto.getRemarks());
    }

    public void validWithdrawal(WithdrawalRequestDto withdrawalRequestDto){
        validateRemarks(withdrawalRequestDto.getRemarks());
        validateMaximumWithdraw(withdrawalRequestDto.getAmount());
    }

    public void validateTransfer(TransferRequestDto transferRequestDto) {
        validateMaximumTransfer(transferRequestDto.getAmount());
        validateRemarks(transferRequestDto.getRemarks());
        validateTransferAccounts(transferRequestDto.getSourceAccountNo(),transferRequestDto.getDestinationAccountNo());
    }

    public void validateRefund(RefundRequestDto refundRequestDto){
        validateRemarks(refundRequestDto.getRemarks());
    }

    public void validateReversal(ReversalRequestDto reversalRequestDto){
        validateRemarks(reversalRequestDto.getRemarks());
    }

    public void validateMaximumDeposit(BigDecimal amount){
        if(amount.compareTo(transactionProperties.getDeposit().getMaxAmount()) > 0){
            throw new InvalidRequestException("Deposit amount exceeds maximum allowed amount");
        }
    }

    public void validateRemarks(String remarks){
        if(remarks != null && remarks.length() > transactionProperties.getRemarks().getMaxLength()){
            throw new InvalidRequestException("Remarks length exceeds maximum allowed length");
        }
    }

    public void validateMaximumWithdraw(BigDecimal amount){
        if(amount.compareTo(transactionProperties.getWithdrawal().getMaxAmount()) > 0){
            throw new InvalidRequestException("Withdraw amount exceeds maximum allowed amount");
        }
    }

    public void validateMaximumTransfer(BigDecimal amount){
        if(amount.compareTo(transactionProperties.getTransfer().getMaxAmount()) > 0){
            throw new InvalidRequestException("Transfer amount exceeds maximum allowed amount");
        }
    }

    public void validateTransferAccounts(String source, String destination){
        if(source.equals(destination)){
            throw new InvalidRequestException("Transfer to same account is not allowed");
        }
    }
}
