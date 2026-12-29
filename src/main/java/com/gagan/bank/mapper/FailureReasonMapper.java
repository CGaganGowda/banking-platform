package com.gagan.bank.mapper;

import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.exception.AccountNotFoundException;
import com.gagan.bank.exception.DuplicateTransactionException;
import com.gagan.bank.exception.MinimumBalanceException;
import com.gagan.bank.exception.InsufficientBalanceException;
import com.gagan.bank.exception.InvalidAccountStatusException;
import com.gagan.bank.exception.InvalidTransactionAmountException;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FailureReasonMapper {

    private static final Map<Class<? extends RuntimeException>, FailureReason> FAILURE_REASON_MAP =
            Map.of(
                    InsufficientBalanceException.class, FailureReason.INSUFFICIENT_BALANCE,
                    AccountNotFoundException.class, FailureReason.ACCOUNT_NOT_FOUND,
                    InvalidAccountStatusException.class, FailureReason.INVALID_ACCOUNT_STATUS,
                    InvalidTransactionAmountException.class, FailureReason.INVALID_AMOUNT,
                    MinimumBalanceException.class, FailureReason.MINIMUM_BALANCE_VIOLATION,
                    DuplicateTransactionException.class, FailureReason.DUPLICATE_TRANSACTION
            );

    public FailureReason resolve(RuntimeException exception){
        Class<?> bestMatch = null;
        FailureReason reason = FailureReason.UNKNOWN;
        for (Map.Entry<Class<? extends RuntimeException>, FailureReason> entry : FAILURE_REASON_MAP.entrySet()) {
            Class<?> mappedClass = entry.getKey();

            if(!mappedClass.isAssignableFrom(exception.getClass())){
                continue;
            }

            if(bestMatch == null || bestMatch.isAssignableFrom(mappedClass)){
                bestMatch = mappedClass;
                reason = entry.getValue();
            }
        }
        return reason;
    }
}
