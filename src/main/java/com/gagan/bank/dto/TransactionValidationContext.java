package com.gagan.bank.dto;

import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import lombok.*;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class TransactionValidationContext {

    private Account primaryAccount;
    private Account secondaryAccount;
    private Transaction originalTransaction;
}
