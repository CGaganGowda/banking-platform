package com.gagan.bank.dto;

import com.gagan.bank.enums.AccountStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountStatusUpdateDto {
    @NotBlank(message = "Account number is required")
    @Pattern(
            regexp = "\\d{12}",
            message = "Account number must contain exactly 12 digits"
    )
    private String accountNumber;
    private AccountStatus accountStatus;
}
