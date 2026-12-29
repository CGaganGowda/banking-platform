package com.gagan.bank.dto;

import com.gagan.bank.enums.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDetailsResponseDto {
    private Long transactionId;
    private String referenceNumber;
    private TransactionType transactionType;
    private TransactionStatus transactionStatus;
    private BigDecimal amount;
    private String sourceAccountNumber;
    private String destinationAccountNumber;
    private Long originalTransactionId;
    private String originalTransactionReferenceNo;
    private Currency currency;
    private String remarks;
    private FailureReason failureReason;
    private Channel channel;
    private InitiatedBy initiatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
