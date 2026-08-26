package com.mgj.servicio_social.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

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

    /**
     * Obtiene el UUID del usuario de la base de datos (ss_usuario.id).
     *
     * Primero intenta leer el atributo personalizado "id" del JWT de Keycloak,
     * que se configura manualmente para usuarios como Admins cuyo UUID de Keycloak
     * puede diferir del ID en la BD.
     *
     * Si ese atributo no está presente, usa el claim "sub" (subject), que para
     * usuarios registrados vía AuthService es idéntico al ID en ss_usuario.
     *
     * @return UUID del usuario o null si no hay autenticación.
     */
    public static UUID getCurrentUserId() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(principal -> principal instanceof Jwt)
                .map(principal -> (Jwt) principal)
                .map(jwt -> {
                    // Try 'ss-id' (as expected by UsuarioController)
                    String customSsId = jwt.getClaimAsString("ss-id");
                    if (customSsId != null && !customSsId.isBlank()) {
                        try {
                            return UUID.fromString(customSsId);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }

                    // Try 'ID' (exact match with the Keycloak attribute name in the UI)
                    String customIdUpper = jwt.getClaimAsString("ID");
                    if (customIdUpper != null && !customIdUpper.isBlank()) {
                        try {
                            return UUID.fromString(customIdUpper);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }

                    // Try 'id' (lowercase fallback)
                    String customId = jwt.getClaimAsString("id");
                    if (customId != null && !customId.isBlank()) {
                        try {
                            return UUID.fromString(customId);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }

                    // Fallback to Keycloak 'sub'
                    String sub = jwt.getClaimAsString("sub");
                    if (sub != null && !sub.isBlank()) {
                        try {
                            return UUID.fromString(sub);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    return null;
                })
                .orElse(null);
    }
}
