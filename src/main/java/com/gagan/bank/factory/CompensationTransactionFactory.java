package com.gagan.bank.factory;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.dto.ReversalRequestDto;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.model.Transaction;

public interface CompensationTransactionFactory {
    Transaction createRefund(Transaction originalTransaction ,RefundRequestDto  refundRequestDto);
    Transaction createReversal(Transaction originalTransaction,  ReversalRequestDto reversalRequestDto);
}
