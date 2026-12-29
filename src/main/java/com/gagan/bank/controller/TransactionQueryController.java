package com.gagan.bank.controller;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSearchRequestDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import com.gagan.bank.service.TransactionQueryService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@AllArgsConstructor
@RequestMapping("/api/v1/transactions")
@RestController
public class TransactionQueryController {

    private final TransactionQueryService transactionQueryService;

    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionDetailsResponseDto> searchId(@PathVariable Long transactionId, Authentication authentication) {
        TransactionDetailsResponseDto transactionDetailsResponseDto = transactionQueryService.searchById(transactionId,authentication);
        return new ResponseEntity<>(transactionDetailsResponseDto, HttpStatus.OK);
    }

    @GetMapping("/reference/{referenceNo}")
    public ResponseEntity<TransactionDetailsResponseDto> searchByReferenceNo(@PathVariable String referenceNo, Authentication authentication) {
        TransactionDetailsResponseDto  transactionDetailsResponseDto = transactionQueryService.searchByReferenceNo(referenceNo,authentication);
        return new ResponseEntity<>(transactionDetailsResponseDto, HttpStatus.OK);
    }

    @PostMapping("/search")
    public ResponseEntity<TransactionPageResponseDto<TransactionSummaryResponseDto>> searchByParams(@RequestBody @Valid TransactionSearchRequestDto searchRequestDto, @PageableDefault(
            size = 20,
            sort = "createdAt",
            direction = Sort.Direction.DESC) Pageable pageable, Authentication authentication) {
        return ResponseEntity.ok(transactionQueryService.search(searchRequestDto, pageable,authentication));
    }
}
