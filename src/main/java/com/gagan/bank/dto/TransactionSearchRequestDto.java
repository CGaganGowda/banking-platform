package com.gagan.bank.dto;

import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import jakarta.validation.constraints.Pattern;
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
public class TransactionSearchRequestDto {
    @Pattern(regexp = "\\d{12}", message = "Account number must be 12 characters long.")
    private String accountNumber;
    private Long customerId;
    private TransactionType transactionType;
    private TransactionStatus transactionStatus;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
    private LocalDateTime fromDate;
    private LocalDateTime toDate;
}
