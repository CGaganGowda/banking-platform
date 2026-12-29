package com.gagan.bank.factory;

import com.gagan.bank.dto.*;
import com.gagan.bank.model.Transaction;

public interface TransactionFactory {
    Transaction createDepositTransaction(DepositRequestDto request);
    Transaction createWithdrawalTransaction(WithdrawalRequestDto request);
    Transaction createTransferTransaction(TransferRequestDto request);
}
