package com.gagan.bank.dto;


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
public class AddressRequestDto {
    @NotBlank
    private String address1;
    private String address2;
    @Pattern(
            regexp = "^[A-Za-z]+(?:[ ][A-Za-z]+)*$",
            message = "City must contain alphabets and spaces only"
    )
    @NotBlank
    private String city;
    @Pattern(
            regexp = "^[A-Za-z]+(?:[ ][A-Za-z]+)*$",
            message = "State must contain alphabets and spaces only"
    )
    @NotBlank
    private String state;
    @Pattern(
            regexp = "^[A-Za-z]+(?:[ ][A-Za-z]+)*$",
            message = "Country must contain alphabets and spaces only"
    )
    @NotBlank
    private String country;
    @Pattern(regexp = "\\d{6}", message = "Zip code must be 6 characters long.")
    @NotBlank
    private String zipcode;
}
