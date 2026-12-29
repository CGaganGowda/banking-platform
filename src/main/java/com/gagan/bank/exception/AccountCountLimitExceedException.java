package com.gagan.bank.exception;

public class AccountCountLimitExceedException extends RuntimeException {
    public AccountCountLimitExceedException(String message) {
        super(message);
    }
}
