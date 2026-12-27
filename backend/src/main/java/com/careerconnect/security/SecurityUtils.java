package com.careerconnect.security;

import com.careerconnect.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static Optional<UserPrincipal> getCurrentPrincipalOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public static UserPrincipal getCurrentPrincipal() {
        return getCurrentPrincipalOptional()
                .orElseThrow(() -> new UnauthorizedException("Authentication is required"));
    }

    public static UUID getCurrentUserId() {
        return getCurrentPrincipal().getId();
    }
}
