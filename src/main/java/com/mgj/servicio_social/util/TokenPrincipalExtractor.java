package com.mgj.servicio_social.util;

import com.mgj.servicio_social.exception.InvalidUserIdentifierException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Component
public class TokenPrincipalExtractor {

    private static final String ADMIN_AUTHORITY = "ROLE_Admin";
    private static final String ESTUDIANTE_AUTHORITY = "ROLE_Estudiante";

    public UUID extractUserId(JwtAuthenticationToken token) {
        return extract(token.getTokenAttributes().get("ss-id"));
    }

    public UUID extractUserId(Jwt jwt) {
        return extract(jwt.getClaimAsString("ss-id"));
    }

    private UUID extract(Object raw) {
        if (raw == null || (raw instanceof String value && value.isBlank())) {
            throw new InvalidUserIdentifierException("Token inválido: falta el claim ss-id");
        }
        try {
            return UUID.fromString(raw.toString());
        } catch (IllegalArgumentException e) {
            throw new InvalidUserIdentifierException("Token inválido: formato de ss-id incorrecto");
        }
    }

    public UUID extractUserIdOrUnauthorized(JwtAuthenticationToken token) {
        try {
            return extractUserId(token);
        } catch (InvalidUserIdentifierException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El token no contiene un identificador de usuario válido (ss-id).");
        }
    }

    public UUID extractUserIdOrUnauthorized(Jwt jwt) {
        try {
            return extractUserId(jwt);
        } catch (InvalidUserIdentifierException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El token no contiene un identificador de usuario válido (ss-id).");
        }
    }

    public boolean isAdmin(JwtAuthenticationToken token) {
        return token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ADMIN_AUTHORITY::equals);
    }

    public boolean isEstudiante(JwtAuthenticationToken token) {
        return token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ESTUDIANTE_AUTHORITY::equals);
    }
}
