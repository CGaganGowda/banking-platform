package com.gagan.bank.dto;

import com.gagan.bank.enums.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReversalRequestDto {

    @NotBlank(message = "Original transaction ID is required.")
    private String originalTransactionNo;
    @NotBlank
    @Size(max = 255, message = "Remarks cannot exceed 255 characters.")
    private String remarks;
    @NotNull
    private Channel channel;
}
