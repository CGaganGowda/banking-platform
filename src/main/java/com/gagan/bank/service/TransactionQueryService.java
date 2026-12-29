package com.gagan.bank.service;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSearchRequestDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

public interface TransactionQueryService {
    TransactionDetailsResponseDto searchById(Long transactionId, Authentication authentication);
    TransactionDetailsResponseDto searchByReferenceNo(String referenceNo, Authentication authentication);
    TransactionPageResponseDto<TransactionSummaryResponseDto> search(TransactionSearchRequestDto searchRequestDto, Pageable pageable,Authentication authentication);
}
