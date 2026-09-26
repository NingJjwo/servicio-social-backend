package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionEntidadDTO;
import com.mgj.servicio_social.dto.evaluacion.EvaluacionEstudianteDTO;
import com.mgj.servicio_social.dto.evaluacion.EvaluacionResumenDTO;
import com.mgj.servicio_social.dto.evaluacion.ReporteAnonimoDTO;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.CurrentUserService;
import com.mgj.servicio_social.service.EvaluacionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/evaluacion")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Retroalimentación Cruzada", description = "Evaluación mutua entre estudiante y entidad al finalizar el servicio social")
public class EvaluacionController {

    private final EvaluacionService evaluacionService;
    private final CurrentUserService currentUserService;

    @PostMapping("/estudiante")
    @PreAuthorize("hasRole('Estudiante')")
    @Operation(summary = "Estudiante evalúa la entidad",
            description = "Califica acompañamiento, aprendizaje y logística (1–5 ★). Solo disponible cuando la postulación está Finalizada.")
    public ResponseEntity<ModeloGenerico> evaluarComoEstudiante(
            @Parameter(description = "UUID de la postulación finalizada") @RequestParam UUID postulacionId,
            @Valid @RequestBody EvaluacionEstudianteDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        String usuario = currentUserService.getUsername(jwt);
        log.info("[Evaluacion] Estudiante={} evalúa entidad en postulacion={}", usuario, postulacionId);

        EvaluacionResumenDTO resultado = evaluacionService.registrarEvaluacion(postulacionId, dto);
        return ResponseEntity.ok(
                GenericData.<EvaluacionResumenDTO>builder().data(resultado).build());
    }

    @PostMapping("/entidad")
    @PreAuthorize("hasRole('Entidad')")
    @Operation(summary = "Entidad evalúa al estudiante",
            description = "Califica compromiso, puntualidad y desempeño (1–5 ★). Solo disponible cuando la postulación está Finalizada.")
    public ResponseEntity<ModeloGenerico> evaluarComoEntidad(
            @Parameter(description = "UUID de la postulación finalizada") @RequestParam UUID postulacionId,
            @Valid @RequestBody EvaluacionEntidadDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        String usuario = currentUserService.getUsername(jwt);
        log.info("[Evaluacion] Entidad={} evalúa estudiante en postulacion={}", usuario, postulacionId);

        EvaluacionResumenDTO resultado = evaluacionService.registrarEvaluacion(postulacionId, dto);
        return ResponseEntity.ok(
                GenericData.<EvaluacionResumenDTO>builder().data(resultado).build());
    }

    @GetMapping("/{postulacionId}")
    @Operation(summary = "Ver evaluaciones de una postulación", description = "Devuelve las evaluaciones registradas (ESTUDIANTE y/o ENTIDAD) para la postulación indicada.")
    public ResponseEntity<ModeloGenerico> getEvaluaciones(
            @Parameter(description = "UUID de la postulación") @PathVariable UUID postulacionId) {

        return ResponseEntity.ok(
                GenericListData.<EvaluacionResumenDTO>builder()
                        .data(evaluacionService.getEvaluacionesPorPostulacion(postulacionId))
                        .build());
    }

    @GetMapping("/reporte-anonimo")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Reporte anónimo de evaluaciones",
            description = "Devuelve promedios globales de todas las evaluaciones sin datos personales. Solo accesible para el coordinador.")
    public ResponseEntity<ModeloGenerico> getReporteAnonimo() {
        log.info("[Evaluacion] Generando reporte anónimo de retroalimentación");
        ReporteAnonimoDTO reporte = evaluacionService.getReporteAnonimo();
        return ResponseEntity.ok(
                GenericData.<ReporteAnonimoDTO>builder().data(reporte).build());
    }

}