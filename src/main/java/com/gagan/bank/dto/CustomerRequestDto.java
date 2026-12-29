package com.gagan.bank.dto;

import jakarta.validation.Valid;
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
public class CustomerRequestDto {
    @NotBlank
    @Pattern(
            regexp = "^(?=.{8,30}$)(?=(?:.*[A-Za-z]){3})(?!.*(?:[A-Za-z].*){16})(?!.*(?:\\d.*){5})[A-Za-z\\d]+$",
            message = "Username must be 8-30 characters long, contain 3-15 letters, and maximum 4 numbers"
    )
    private String username;
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9])[\\x20-\\x7E]{8,64}$",
            message = "Password must be 8-64 printable ASCII characters and contain at least one letter, one number and one special character"
    )
    @NotBlank
    private String password;
    @Pattern(
            regexp = "^[A-Za-z]+$",
            message = "First name must contain alphabets only"
    )
    @NotBlank
    private String firstName;
    @Pattern(
            regexp = "^[A-Za-z]+$",
            message = "Last name must contain alphabets only"
    )
    @NotBlank
    private String lastName;
    @Email
    @NotBlank
    private String email;
    @Pattern(
            regexp = "\\d{10}",
            message = "Phone no. must contain exactly 10 digits"
    )
    @NotBlank
    private String phone;
    @Valid
    private AddressRequestDto addressRequestDto;
}
