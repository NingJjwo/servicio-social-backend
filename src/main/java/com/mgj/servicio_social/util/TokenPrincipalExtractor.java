package com.mgj.servicio_social.util;

import com.mgj.servicio_social.exception.BadRequestException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TokenPrincipalExtractor {

    private static final String ADMIN_AUTHORITY = "ROLE_Admin";

    public UUID extractUserId(JwtAuthenticationToken token) {
        Object raw = token.getTokenAttributes().get("ss-id");
        if (raw == null) {
            throw new BadRequestException("Token inválido: falta el claim ss-id");
        }
        try {
            return UUID.fromString(raw.toString());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Token inválido: formato de ss-id incorrecto");
        }
    }

    public boolean isAdmin(JwtAuthenticationToken token) {
        return token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ADMIN_AUTHORITY::equals);
    }
}
