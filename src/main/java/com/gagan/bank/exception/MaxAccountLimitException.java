package com.gagan.bank.exception;

public class MaxAccountLimitException extends RuntimeException{
    public MaxAccountLimitException(String message){
        super(message);
    }
}
