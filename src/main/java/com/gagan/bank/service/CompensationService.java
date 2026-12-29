package com.gagan.bank.service;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.dto.ReversalRequestDto;
import com.gagan.bank.dto.TransactionResponseDto;

public interface CompensationService {
    TransactionResponseDto refund(RefundRequestDto refundRequestDto);
    TransactionResponseDto reversal(ReversalRequestDto reversalRequestDto);
}
