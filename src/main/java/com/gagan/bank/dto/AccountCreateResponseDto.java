package com.gagan.bank.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountCreateResponseDto {
    private String accountNumber;
    private String accountType;
    private String accountStatus;
    private BigDecimal balance;
    private Long customer_id;
}
