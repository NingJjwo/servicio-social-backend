package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.DashboardEntidadDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.service.CurrentUserService;
import com.mgj.servicio_social.service.DashboardEntidadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard/entidad")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Entidad', 'Admin', 'Coordinador')")
@Tag(name = "Dashboard Entidad", description = "Métricas y resumen de actividades y progreso estudiantil para entidades receptoras")
public class DashboardEntidadController {

    private final DashboardEntidadService dashboardEntidadService;
    private final CurrentUserService currentUserService;

    @GetMapping("/resumen")
    @Operation(summary = "Resumen de actividades y colegios para el dashboard de la entidad")
    public ResponseEntity<DashboardEntidadDTO> getResumen(
            JwtAuthenticationToken token,
            @RequestParam(required = false) UUID entidadId) {

        UUID idEntidad = Optional.ofNullable(entidadId)
                .or(() -> Optional.ofNullable(token).map(currentUserService::getEntidadReceptoraId))
                .orElseThrow(() -> new BadRequestException("No se pudo identificar la entidad receptora."));

        validarEntidadPropia(token, idEntidad);

        DashboardEntidadDTO resumen = dashboardEntidadService.getResumen(idEntidad);
        return ResponseEntity.ok(resumen);
    }

    private void validarEntidadPropia(JwtAuthenticationToken token, UUID idEntidad) {
        if (token == null) {
            return;
        }
        currentUserService.findEntidadReceptoraId(currentUserService.getUserId(token))
                .filter(propia -> !propia.equals(idEntidad))
                .ifPresent(propia -> {
                    throw new AccessDeniedException("La entidad solicitada no pertenece al usuario autenticado");
                });
    }
}