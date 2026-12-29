package com.gagan.bank.security;

import com.gagan.bank.enums.Role;
import org.springframework.security.core.Authentication;

public final class AuthenticationUtils {

    private AuthenticationUtils() {
    }

    public static boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> Role.ROLE_ADMIN.name().equals(authority.getAuthority()));
    }
}
