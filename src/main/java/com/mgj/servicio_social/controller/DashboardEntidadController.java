package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.DashboardEntidadDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.DashboardEntidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard/entidad")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Entidad', 'Admin', 'Coordinador')")
@Tag(name = "Dashboard Entidad", description = "Métricas y resumen de actividades y progreso estudiantil para entidades receptoras")
public class DashboardEntidadController {

    private final DashboardEntidadService dashboardEntidadService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping("/resumen")
    @Operation(summary = "Resumen de actividades y colegios para el dashboard de la entidad")
    public ResponseEntity<DashboardEntidadDTO> getResumen(
            JwtAuthenticationToken token,
            @RequestParam(required = false) UUID entidadId) {

        UUID idFinal = entidadId;
        if (idFinal == null && token != null) {
            idFinal = extraerEntidadId(token);
        }

        if (idFinal == null) {
            throw new BadRequestException("No se pudo identificar la entidad receptora.");
        }

        DashboardEntidadDTO resumen = dashboardEntidadService.getResumen(idFinal);
        return ResponseEntity.ok(resumen);
    }

    private UUID extraerEntidadId(JwtAuthenticationToken token) {
        Object entIdClaim = token.getTokenAttributes().get("id_ent_ss");
        if (entIdClaim == null) {
            entIdClaim = token.getTokenAttributes().get("ss-id-ent-edu");
        }
        if (entIdClaim != null) {
            try {
                return UUID.fromString(entIdClaim.toString());
            } catch (Exception ignored) {}
        }

        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr != null) {
            try {
                UUID usuarioId = UUID.fromString(idUsuarioStr.toString());
                Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
                if (usuario != null && usuario.getEntidadSs() != null) {
                    return usuario.getEntidadSs().getId();
                }
            } catch (Exception ignored) {}
        }

        Object emailObj = token.getTokenAttributes().get("email");
        if (emailObj == null) {
            emailObj = token.getTokenAttributes().get("preferred_username");
        }
        if (emailObj != null) {
            String emailStr = emailObj.toString();
            Usuario usuario = usuarioRepository.findByCorreo(emailStr)
                    .or(() -> usuarioRepository.findByCorreoIgnoreCase(emailStr))
                    .orElse(null);
            if (usuario != null && usuario.getEntidadSs() != null) {
                return usuario.getEntidadSs().getId();
            }
        }

        return null;
    }
}
