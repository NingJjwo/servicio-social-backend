package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionEntidadDTO;
import com.mgj.servicio_social.dto.evaluacion.EvaluacionEstudianteDTO;
import com.mgj.servicio_social.dto.evaluacion.EvaluacionResumenDTO;
import com.mgj.servicio_social.dto.evaluacion.ReporteAnonimoDTO;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/evaluacion")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Retroalimentación Cruzada", description = "HUSSO-10: Evaluación mutua entre estudiante y entidad al finalizar el servicio social")
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    @PostMapping("/estudiante")
    @PreAuthorize("hasRole('Estudiante')")
    @Operation(summary = "Estudiante evalúa la entidad", description = "CI-2: Califica acompañamiento, aprendizaje y logística (1–5 ★). "
            +
            "Solo disponible cuando la postulación está Finalizada (CI-1).")
    public ResponseEntity<ModeloGenerico> evaluarComoEstudiante(
            @Parameter(description = "UUID de la postulación finalizada") @RequestParam UUID postulacionId,
            @Valid @RequestBody EvaluacionEstudianteDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        String usuario = jwt.getClaimAsString("preferred_username");
        log.info("[HUSSO-10] Estudiante={} evalúa entidad en postulacion={}", usuario, postulacionId);

        EvaluacionResumenDTO resultado = evaluacionService.registrarEvaluacion(postulacionId, dto);
        return ResponseEntity.ok(
                GenericData.<EvaluacionResumenDTO>builder().data(resultado).build());
    }

    @PostMapping("/entidad")
    @PreAuthorize("hasRole('Entidad')")
    @Operation(summary = "Entidad evalúa al estudiante", description = "CI-3: Califica compromiso, puntualidad y desempeño (1–5 ★). "
            +
            "Solo disponible cuando la postulación está Finalizada (CI-1).")
    public ResponseEntity<ModeloGenerico> evaluarComoEntidad(
            @Parameter(description = "UUID de la postulación finalizada") @RequestParam UUID postulacionId,
            @Valid @RequestBody EvaluacionEntidadDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        String usuario = jwt.getClaimAsString("preferred_username");
        log.info("[HUSSO-10] Entidad={} evalúa estudiante en postulacion={}", usuario, postulacionId);

        EvaluacionResumenDTO resultado = evaluacionService.registrarEvaluacion(postulacionId, dto);
        return ResponseEntity.ok(
                GenericData.<EvaluacionResumenDTO>builder().data(resultado).build());
    }

    @GetMapping("/{postulacionId}")
    @Operation(summary = "Ver evaluaciones de una postulación", description = "Devuelve las evaluaciones registradas (ESTUDIANTE y/o ENTIDAD) para la postulación indicada.")
    public ResponseEntity<ModeloGenerico> getEvaluaciones(
            @Parameter(description = "UUID de la postulación") @PathVariable UUID postulacionId) {

        List<EvaluacionResumenDTO> evaluaciones = evaluacionService.getEvaluacionesPorPostulacion(postulacionId);

        return ResponseEntity.ok(
                GenericListData.<EvaluacionResumenDTO>builder().data(evaluaciones).build());
    }

    @GetMapping("/reporte-anonimo")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Reporte anónimo de evaluaciones", description = "CI-5: Devuelve promedios globales de todas las evaluaciones sin datos personales. "
            +
            "Solo accesible para el coordinador.")
    public ResponseEntity<ModeloGenerico> getReporteAnonimo() {
        log.info("[HUSSO-10] Generando reporte anónimo de retroalimentación");
        ReporteAnonimoDTO reporte = evaluacionService.getReporteAnonimo();
        return ResponseEntity.ok(
                GenericData.<ReporteAnonimoDTO>builder().data(reporte).build());
    }

    @SuppressWarnings("unused")
    private ResponseEntity<ModeloGenerico> ok(String mensaje) {
        return ResponseEntity.ok(GenericResponse.builder().mensaje(mensaje).build());
    }
}
