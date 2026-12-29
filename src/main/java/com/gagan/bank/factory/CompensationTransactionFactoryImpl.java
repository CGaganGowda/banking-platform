package com.gagan.bank.factory;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.dto.ReversalRequestDto;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.InitiatedBy;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.service.generator.TransactionReferenceGenerator;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class CompensationTransactionFactoryImpl implements CompensationTransactionFactory{

    private final TransactionReferenceGenerator transactionReferenceGenerator;

    @Override
    public Transaction createRefund(Transaction originalTransaction, RefundRequestDto refundRequestDto) {
        Transaction compensation = new Transaction();
        compensation.setAmount(originalTransaction.getAmount());
        compensation.setInitiatedBy(InitiatedBy.ADMIN);
        compensation.setCurrency(originalTransaction.getCurrency() != null ? originalTransaction.getCurrency() : Currency.INR);
        compensation.setOriginalTransaction(originalTransaction);
        compensation.setChannel(refundRequestDto.getChannel());
        compensation.setRemarks(refundRequestDto.getRemarks());
        compensation.setTransactionType(TransactionType.REFUND);
        compensation.setReferenceNumber(transactionReferenceGenerator.generateReferenceNumber());
        setCompensationAccounts(compensation, originalTransaction);
        return compensation;
    }

    @Override
    public Transaction createReversal(Transaction originalTransaction, ReversalRequestDto reversalRequestDto) {
        Transaction compensation = new Transaction();
        compensation.setAmount(originalTransaction.getAmount());
        compensation.setInitiatedBy(InitiatedBy.ADMIN);
        compensation.setCurrency(originalTransaction.getCurrency() != null ? originalTransaction.getCurrency() : Currency.INR);
        compensation.setOriginalTransaction(originalTransaction);
        compensation.setChannel(reversalRequestDto.getChannel());
        compensation.setRemarks(reversalRequestDto.getRemarks());
        compensation.setTransactionType(TransactionType.REVERSAL);
        compensation.setReferenceNumber(transactionReferenceGenerator.generateReferenceNumber());
        setCompensationAccounts(compensation, originalTransaction);
        return compensation;
    }

    private void setCompensationAccounts(Transaction compensation, Transaction originalTransaction) {
        switch (originalTransaction.getTransactionType()) {
            case DEPOSIT : {
                compensation.setSourceAccount(originalTransaction.getDestinationAccount());
                compensation.setDestinationAccount(null);
            }
            break;
            case WITHDRAWAL: {
                compensation.setSourceAccount(null);
                compensation.setDestinationAccount(originalTransaction.getSourceAccount());
            }
            break;
            case TRANSFER:{
                compensation.setSourceAccount(originalTransaction.getDestinationAccount());
                compensation.setDestinationAccount(originalTransaction.getSourceAccount());
            }
            break;
            default: throw new IllegalStateException("Unsupported original transaction type: " + originalTransaction.getTransactionType());
        }
    }
}
