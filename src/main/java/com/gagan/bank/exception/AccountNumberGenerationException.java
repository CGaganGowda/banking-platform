package com.gagan.bank.exception;

public class AccountNumberGenerationException extends RuntimeException {
    public AccountNumberGenerationException(String message) {
        super(message);
    }
}
