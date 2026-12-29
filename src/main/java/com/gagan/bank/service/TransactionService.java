package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import org.springframework.security.core.Authentication;

public interface TransactionService {
    TransactionResponseDto deposit(DepositRequestDto depositRequestDto, Authentication authentication);
    TransactionResponseDto withdrawal(WithdrawalRequestDto withdrawalRequestDto, Authentication authentication);
    TransactionResponseDto transfer(TransferRequestDto transferRequestDto, Authentication authentication);
}
