package com.gagan.bank.controller;

import com.gagan.bank.dto.*;
import com.gagan.bank.service.CompensationService;
import com.gagan.bank.service.TransactionService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RequestMapping("/api/v1/transactions")
@RestController
public class TransactionController {

    private final TransactionService transactionService;
    private final CompensationService compensationService;

    @PostMapping("deposit")
    public ResponseEntity<TransactionResponseDto> depositAmount(@RequestBody @Valid DepositRequestDto depositRequestDto, Authentication authentication){
        TransactionResponseDto responseDto = transactionService.deposit(depositRequestDto,authentication);
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PostMapping("withdrawal")
    public ResponseEntity<TransactionResponseDto> withdrawAmount(@RequestBody @Valid WithdrawalRequestDto withdrawalRequestDto, Authentication authentication){
        TransactionResponseDto responseDto = transactionService.withdrawal(withdrawalRequestDto,authentication);
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PostMapping("transfer")
    public ResponseEntity<TransactionResponseDto> transferAmount(@RequestBody @Valid TransferRequestDto transferRequestDto, Authentication authentication){
        TransactionResponseDto responseDto = transactionService.transfer(transferRequestDto,authentication);
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PostMapping("refund")
    public ResponseEntity<TransactionResponseDto> refundAmount(@RequestBody @Valid RefundRequestDto refundRequestDto){
        TransactionResponseDto responseDto = compensationService.refund(refundRequestDto);
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @PostMapping("reversal")
    public ResponseEntity<TransactionResponseDto> reversalAmount(@RequestBody @Valid ReversalRequestDto reversalRequestDto){
        TransactionResponseDto responseDto = compensationService.reversal(reversalRequestDto);
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

}
