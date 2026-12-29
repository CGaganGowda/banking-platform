package com.gagan.bank.dto;

import com.gagan.bank.enums.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponseDto {
    private String referenceNumber;
    private Long transactionId;
    private TransactionType transactionType;
    private TransactionStatus transactionStatus;
    private BigDecimal amount;
    private String sourceAccountNumber;
    private String destinationAccountNumber;
    private String originalTransactionId;
    private Currency currency;
    private String remarks;
    private String failureReason;
    private Channel channel;
    private InitiatedBy initiatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
