package com.gagan.bank.dto;

import com.gagan.bank.enums.Channel;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TransferRequestDto {

    @NotBlank(message = "Account number is required")
    @Pattern(
            regexp = "\\d{12}",
            message = "Account number must contain exactly 12 digits"
    )
    private String sourceAccountNo;
    @NotBlank(message = "Account number is required")
    @Pattern(
            regexp = "\\d{12}",
            message = "Account number must contain exactly 12 digits"
    )
    private String destinationAccountNo;
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal amount;
    @Size(max = 255)
    @NotBlank
    private String remarks;
    @NotNull
    private Channel channel;
}
