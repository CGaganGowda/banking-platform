package com.gagan.bank.service;


import com.gagan.bank.dto.*;
import com.gagan.bank.model.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;

public interface AccountService {
    AccountCreateResponseDto createAccount(AccountCreateRequestDto accountCreateRequestDto,Authentication authentication);
    AccountDto getAccount(String accountNo, Authentication authentication);
    Page<AccountDto> getAllAccounts(Long customerId,Pageable pageable,Authentication authentication);
    AccountDto updateAccountStatus(AccountStatusUpdateDto accountStatusUpdateDto);
    void closeAccount(String accountNo);
    void deposit(Account account, BigDecimal amount);
    void withdrawal(Account account, BigDecimal amount);
    void transfer(Account source, Account destination,BigDecimal amount);
    void refund(TransactionValidationContext transactionValidationContext);
    void reversal(TransactionValidationContext transactionValidationContext);
}
