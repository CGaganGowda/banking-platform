package com.gagan.bank.exception;


import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler{

    @ExceptionHandler(AccountNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleAccountNotFoundException(AccountNotFoundException exception, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleUserNotFoundException(UserNotFoundException exception, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(AlreadyExistsException.class)
    public ResponseEntity<ErrorDetails> handleAlreadyExistsException(AlreadyExistsException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "USER_ALREADY_EXISTS", exception.getMessage(), request);
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleCustomerNotFoundException(CustomerNotFoundException exception, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(AddressNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleAddressNotFoundException(AddressNotFoundException exception, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleTransactionNotFoundException(TransactionNotFoundException exception, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(AccountCountLimitExceedException.class)
    public ResponseEntity<ErrorDetails> handleAccountCountLimitExceedException(AccountCountLimitExceedException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "ACCOUNT_COUNT_LIMIT_EXCEED", exception.getMessage(), request);
    }

    @ExceptionHandler(MinimumBalanceException.class)
    public ResponseEntity<ErrorDetails> handleMinimumBalanceException(MinimumBalanceException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "MINIMUM_START_BALANCE", exception.getMessage(), request);
    }

    @ExceptionHandler(MaxAccountLimitException.class)
    public ResponseEntity<ErrorDetails> handleMaxAccountLimitException(MaxAccountLimitException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "MAX_ACCOUNT_LIMIT", exception.getMessage(), request);
    }

    @ExceptionHandler(AccountStatusUpdateBalanceException.class)
    public ResponseEntity<ErrorDetails> handleAccountStatusUpdateBalanceException(AccountStatusUpdateBalanceException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "BALANCE_NOT_EMPTY", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidAccountStatusException.class)
    public ResponseEntity<ErrorDetails> handleInvalidAccountStatusException(InvalidAccountStatusException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_ACCOUNT_STATUS", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidTransactionAmountException.class)
    public ResponseEntity<ErrorDetails> handleInvalidTransactionAmountException(InvalidTransactionAmountException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_TRANSACTION_AMOUNT", exception.getMessage(), request);
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ErrorDetails> handleInsufficientBalanceException(InsufficientBalanceException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INSUFFICIENT_BALANCE", exception.getMessage(), request);
    }

    @ExceptionHandler(IllegalTransactionStateException.class)
    public ResponseEntity<ErrorDetails> handleIllegalTransactionStateException(IllegalTransactionStateException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_TRANSACTION_STATUS", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorDetails> handleInvalidRequestException(InvalidRequestException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_DATA", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidReferenceNumberException.class)
    public ResponseEntity<ErrorDetails> handleInvalidReferenceNumberException(InvalidReferenceNumberException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REFERENCE_NUMBER", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidTransactionTypeException.class)
    public ResponseEntity<ErrorDetails> handleInvalidTransactionTypeException(InvalidTransactionTypeException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_TRANSACTION_TYPE", exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateTransactionException.class)
    public ResponseEntity<ErrorDetails> handleDuplicateTransactionException(DuplicateTransactionException exception, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, "DUPLICATE_TRANSACTION", exception.getMessage(), request);
    }

    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<ErrorDetails> handleTooManyLoginAttemptsException(TooManyLoginAttemptsException exception, WebRequest request) {
        return error(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_LOGIN_ATTEMPTS", exception.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDetails> handleAccessDeniedException(AccessDeniedException exception, WebRequest request) {
        return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", exception.getMessage(), request);
    }

    @ExceptionHandler(AccountNumberGenerationException.class)
    public ResponseEntity<ErrorDetails> handleAccountNumberGenerationException(AccountNumberGenerationException exception, WebRequest request){
        log.error("Account number generation exhausted", exception);
        return error(HttpStatus.SERVICE_UNAVAILABLE, "ACCOUNT_NUMBER_GENERATION_FAILED", exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDetails> handleDataIntegrityViolationException(
            DataIntegrityViolationException exception, WebRequest request) {
        log.error("Data integrity violation", exception);
        return error(HttpStatus.CONFLICT, "DATA_CONFLICT", "A conflicting record already exists.", request);
    }

    /**
     * Raised when two requests modified the same account (or transaction) concurrently and this one lost.
     * Nothing was applied, so the client can safely retry.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorDetails> handleOptimisticLockingFailureException(
            OptimisticLockingFailureException exception, WebRequest request) {
        log.warn("Concurrent modification detected: {}", exception.getMessage());
        return error(HttpStatus.CONFLICT, "CONCURRENT_MODIFICATION",
                "The resource was modified by another request. Please retry.", request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorDetails> handleBadCredentialsException(BadCredentialsException exception, WebRequest request) {
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password.", request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleUnhandledException(Exception exception, WebRequest request) {
        log.error("Unhandled exception", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred. Please try again later.", request);
    }

    private ResponseEntity<ErrorDetails> error(HttpStatus status, String errorCode, String message, WebRequest request) {
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                message,
                request.getDescription(false),
                errorCode
        );
        return new ResponseEntity<>(errorDetails, status);
    }

}
