package com.gagan.bank.service;

import com.gagan.bank.dto.LoginRequestDto;
import com.gagan.bank.dto.LoginResponseDto;

public interface AuthService {

    LoginResponseDto login(LoginRequestDto loginRequestDto);
}
