package com.gagan.bank.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Setter
@Getter
public class LoginResponseDto {
    private String accessToken;
    private String tokenType;
    private long expiresIn;
}
