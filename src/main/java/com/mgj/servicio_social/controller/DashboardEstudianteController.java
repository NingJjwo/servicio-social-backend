package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/dashboard/estudiante")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Estudiante', 'Admin')")
public class DashboardEstudianteController {

    private final DashboardService dashboardService;

    @GetMapping("/resumen")
    public ResponseEntity<ModeloGenerico> getResumen(JwtAuthenticationToken token) {
        log.info("Accediendo al resumen del estudiante");
        UUID estudianteId = getUsuarioId(token);
        
        try {
            return ResponseEntity.ok(dashboardService.getDetalleEstudiante(estudianteId));
        } catch (Exception e) {
            log.error("Error al obtener resumen de estudiante: {}", e.getMessage(), e);
            throw e;
        }
    }

    private UUID getUsuarioId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) {
            // Log para ayudar a depurar si el token no trae el ss-id
            log.error("Token JWT no contiene el claim 'ss-id'. Claims disponibles: {}", token.getTokenAttributes().keySet());
            throw new BadRequestException("Token inválido: falta el claim ss-id. No se pudo identificar al estudiante.");
        }
        try {
            return UUID.fromString(idUsuarioStr.toString());
        } catch (IllegalArgumentException e) {
            log.error("Formato de ss-id inválido: {}", idUsuarioStr);
            throw new BadRequestException("Token inválido: formato de ss-id incorrecto");
        }
    }
}
