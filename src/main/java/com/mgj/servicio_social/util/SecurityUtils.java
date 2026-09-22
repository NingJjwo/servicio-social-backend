package com.mgj.servicio_social.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
public class SecurityUtils {

    public static String getCurrentUserEmail() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(principal -> principal instanceof Jwt)
                .map(principal -> ((Jwt) principal).getClaimAsString("email"))
                .orElse("SYSTEM");
    }

    public static String getCurrentUserName() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(principal -> principal instanceof Jwt)
                .map(principal -> ((Jwt) principal).getClaimAsString("preferred_username"))
                .orElse("SYSTEM");
    }

    public static UUID getCurrentUserId() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(principal -> principal instanceof Jwt)
                .map(principal -> (Jwt) principal)
                .map(jwt -> resolveClaimUuid(jwt, List.of("ss-id", "ID", "id", "sub")))
                .orElse(null);
    }

    private static UUID resolveClaimUuid(Jwt jwt, List<String> claimNames) {
        return claimNames.stream()
                .map(claim -> parseUuidClaim(jwt, claim))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private static UUID parseUuidClaim(Jwt jwt, String claimName) {
        String value = jwt.getClaimAsString(claimName);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
