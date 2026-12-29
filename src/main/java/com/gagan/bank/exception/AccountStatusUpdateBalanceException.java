package com.gagan.bank.exception;

public class AccountStatusUpdateBalanceException extends RuntimeException{
    public AccountStatusUpdateBalanceException(String message) {
        super(message);
    }
}
