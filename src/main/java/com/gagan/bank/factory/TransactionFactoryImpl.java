package com.gagan.bank.factory;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.Channel;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.InitiatedBy;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.service.generator.TransactionReferenceGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransactionFactoryImpl implements TransactionFactory {

    private final TransactionReferenceGenerator transactionReferenceGenerator;

    @Override
    public Transaction createDepositTransaction(DepositRequestDto request) {

        return createBaseTransaction(
                request.getAmount(),
                request.getRemarks(),
                request.getChannel(),
                TransactionType.DEPOSIT);
    }

    @Override
    public Transaction createWithdrawalTransaction(WithdrawalRequestDto request) {

        return createBaseTransaction(
                request.getAmount(),
                request.getRemarks(),
                request.getChannel(),
                TransactionType.WITHDRAWAL);
    }

    @Override
    public Transaction createTransferTransaction(TransferRequestDto request) {

        return createBaseTransaction(
                request.getAmount(),
                request.getRemarks(),
                request.getChannel(),
                TransactionType.TRANSFER
        );
    }

    private Transaction createBaseTransaction(
            java.math.BigDecimal amount,
            String remarks,
            Channel channel,
            TransactionType transactionType) {

        Transaction transaction = new Transaction();

        transaction.setReferenceNumber(
                transactionReferenceGenerator.generateReferenceNumber());

        transaction.setAmount(amount);
        transaction.setRemarks(remarks);
        transaction.setChannel(channel);
        transaction.setCurrency(Currency.INR);
        transaction.setInitiatedBy(InitiatedBy.CUSTOMER);
        transaction.setTransactionType(transactionType);

        return transaction;
    }
}
