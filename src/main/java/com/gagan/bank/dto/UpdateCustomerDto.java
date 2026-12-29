package com.gagan.bank.dto;


import jakarta.validation.constraints.Email;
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
public class UpdateCustomerDto {
    @Pattern(
            regexp = "^[A-Za-z]+$",
            message = "First name must contain alphabets only"
    )
    @NotBlank
    private String firstName;
    @Pattern(
            regexp = "^[A-Za-z]+$",
            message = "First name must contain alphabets only"
    )
    @NotBlank
    private String lastName;
}
