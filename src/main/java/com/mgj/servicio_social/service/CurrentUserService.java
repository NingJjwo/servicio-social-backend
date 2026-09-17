package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.TokenPrincipalExtractor;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final TokenPrincipalExtractor tokenPrincipalExtractor;
    private final UsuarioRepository usuarioRepository;

    public UUID getUserId(JwtAuthenticationToken token) {
        return tokenPrincipalExtractor.extractUserId(token);
    }

    public UUID getUserId(Jwt jwt) {
        return tokenPrincipalExtractor.extractUserId(jwt);
    }

    public UUID getUserIdOrUnauthorized(JwtAuthenticationToken token) {
        return tokenPrincipalExtractor.extractUserIdOrUnauthorized(token);
    }

    public UUID getUserIdOrUnauthorized(Jwt jwt) {
        return tokenPrincipalExtractor.extractUserIdOrUnauthorized(jwt);
    }

    public String getUsername(Jwt jwt) {
        return jwt.getClaimAsString("preferred_username");
    }

    public UUID getEntidadEducativaId(JwtAuthenticationToken token) {
        return getEntidadEducativaId(getUserId(token));
    }

    public UUID getEntidadEducativaId(Jwt jwt) {
        return getEntidadEducativaId(getUserId(jwt));
    }

    private UUID getEntidadEducativaId(UUID usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado en base de datos"));
        if (usuario.getEntidadEducativa() == null) {
            throw new BadRequestException("El usuario no tiene una institución educativa asignada");
        }
        return usuario.getEntidadEducativa().getId();
    }

    public UUID getEntidadReceptoraId(JwtAuthenticationToken token) {
        return resolveEntidadReceptoraId(token)
                .orElseThrow(() -> new BadRequestException("No se pudo identificar la entidad receptora."));
    }

    private Optional<UUID> resolveEntidadReceptoraId(JwtAuthenticationToken token) {
        Optional<UUID> fromClaim = extractEntidadReceptoraClaim(token);
        if (fromClaim.isPresent()) {
            return fromClaim;
        }

        UUID usuarioId = tokenPrincipalExtractor.extractUserId(token);
        Optional<UUID> fromUsuario = resolveEntidadReceptoraPorUsuarioId(usuarioId);
        if (fromUsuario.isPresent()) {
            return fromUsuario;
        }

        return resolveEntidadReceptoraPorEmail(token);
    }

    private Optional<UUID> extractEntidadReceptoraClaim(JwtAuthenticationToken token) {
        Object entIdClaim = token.getTokenAttributes().get("id_ent_ss");
        if (entIdClaim == null) {
            entIdClaim = token.getTokenAttributes().get("ss-id-ent-edu");
        }
        if (entIdClaim == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(entIdClaim.toString()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<UUID> resolveEntidadReceptoraPorUsuarioId(UUID usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .map(Usuario::getEntidadSs)
                .map(Entidad::getId);
    }

    private Optional<UUID> resolveEntidadReceptoraPorEmail(JwtAuthenticationToken token) {
        Object emailObj = token.getTokenAttributes().get("email");
        if (emailObj == null) {
            emailObj = token.getTokenAttributes().get("preferred_username");
        }
        if (emailObj == null) {
            return Optional.empty();
        }
        String email = emailObj.toString();
        return usuarioRepository.findByCorreo(email)
                .or(() -> usuarioRepository.findByCorreoIgnoreCase(email))
                .map(Usuario::getEntidadSs)
                .map(Entidad::getId);
    }
}
