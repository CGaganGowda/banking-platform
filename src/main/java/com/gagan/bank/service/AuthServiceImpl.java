package com.gagan.bank.service;

import com.gagan.bank.dto.LoginRequestDto;
import com.gagan.bank.dto.LoginResponseDto;
import com.gagan.bank.security.LoginAttemptService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;


@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    private final LoginAttemptService loginAttemptService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtEncoder jwtEncoder, LoginAttemptService loginAttemptService) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.loginAttemptService = loginAttemptService;
    }

    @Value("${security.jwt.issuer}")
    private String issuer;

    @Value("${security.jwt.expiration}")
    private Duration expiration;

    @Override
    public LoginResponseDto login(LoginRequestDto loginRequestDto) {

        String username = loginRequestDto.getUsername();
        loginAttemptService.assertNotLocked(username);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, loginRequestDto.getPassword()));
        } catch (BadCredentialsException e) {
            loginAttemptService.recordFailure(username);
            throw e;
        }
        loginAttemptService.recordSuccess(username);

        Instant now = Instant.now();
        Instant expiresAt = now.plus(expiration);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .id(java.util.UUID.randomUUID().toString())
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("roles", authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList())
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        return new LoginResponseDto(accessToken,"Bearer",expiration.getSeconds());
    }
}