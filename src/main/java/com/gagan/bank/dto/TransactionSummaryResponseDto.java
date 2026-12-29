package com.gagan.bank.dto;

import com.gagan.bank.enums.Channel;
import com.gagan.bank.enums.FailureReason;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TransactionSummaryResponseDto {
    private Long transactionId;
    private String referenceNumber;
    private TransactionType transactionType;
    private TransactionStatus transactionStatus;
    private BigDecimal amount;
    private String sourceAccountNumber;
    private String destinationAccountNumber;
    private FailureReason failureReason;
    private Channel channel;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
