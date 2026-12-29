package com.gagan.bank.exception;

public class InvalidReferenceNumberException extends RuntimeException{
    public InvalidReferenceNumberException(String message){
        super(message);
    }
}
