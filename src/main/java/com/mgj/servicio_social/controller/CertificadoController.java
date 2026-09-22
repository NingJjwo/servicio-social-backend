package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.dto.certificado.TrazabilidadDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.CertificadoService;
import com.mgj.servicio_social.service.CurrentUserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/certificado")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Certificado de Cumplimiento", description = "Generación y gestión del certificado de servicio social")
public class CertificadoController {

    private final CertificadoService certificadoService;
    private final CurrentUserService currentUserService;

    @GetMapping("/estado")
    @Operation(
        summary = "Obtener estado del certificado",
        description = "Verifica si el estudiante autenticado cumplió la meta de horas. Siempre retorna el porcentaje de avance."
    )
    public CertificadoEstadoDTO getEstado(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = currentUserService.getUserIdOrUnauthorized(jwt);
        log.info("[Certificado] /estado consultado por estudianteId={}", estudianteId);
        return certificadoService.getEstado(estudianteId);
    }

    @GetMapping("/descargar")
    @Operation(
        summary = "Descargar certificado PDF",
        description = "Genera el PDF del certificado con firma digital textual de la entidad y la institución educativa, y registra el evento."
    )
    public ResponseEntity<byte[]> descargar(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = currentUserService.getUserIdOrUnauthorized(jwt);
        String generadoPor = currentUserService.getUsername(jwt);
        log.info("[Certificado] Solicitud de descarga de certificado estudianteId={} usuario={}",
                estudianteId, generadoPor);
        byte[] pdfBytes = certificadoService.generarCertificadoPdf(estudianteId, generadoPor);
        String nombreArchivo = "certificado_servicio_social.pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(pdfBytes);
    }

    @GetMapping("/estudiante/{estudianteId}/descargar")
    @PreAuthorize("hasAnyRole('Coordinador', 'Entidad', 'Estudiante')")
    @Operation(
        summary = "Descargar certificado PDF de estudiante",
        description = "Genera el PDF del certificado del estudiante especificado si ya cumplió la meta de horas de servicio social."
    )
    public ResponseEntity<byte[]> descargarEstudiante(
            @Parameter(description = "UUID del estudiante") @PathVariable UUID estudianteId,
            @AuthenticationPrincipal Jwt jwt) {
        String generadoPor = currentUserService.getUsername(jwt);
        log.info("[Certificado] Solicitud de descarga de certificado para estudianteId={} por usuario={}",
                estudianteId, generadoPor);
        byte[] pdfBytes = certificadoService.generarCertificadoPdf(estudianteId, generadoPor);
        String nombreArchivo = "certificado_servicio_social_" + estudianteId + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(pdfBytes);
    }

    @GetMapping("/estudiante/{estudianteId}/estado")
    @PreAuthorize("hasAnyRole('Coordinador', 'Entidad', 'Estudiante')")
    @Operation(
        summary = "Obtener estado del certificado de un estudiante",
        description = "Verifica si el estudiante especificado cumplió la meta de horas de servicio social."
    )
    public CertificadoEstadoDTO getEstadoEstudiante(
            @Parameter(description = "UUID del estudiante") @PathVariable UUID estudianteId) {
        log.info("[Certificado] /estudiante/{}/estado consultado", estudianteId);
        return certificadoService.getEstado(estudianteId);
    }

    @GetMapping("/trazabilidad")
    @Operation(
        summary = "Historial de trazabilidad del certificado",
        description = "Lista todos los eventos registrados del certificado del estudiante (generación, reimpresión, validación)."
    )
    public GenericListData<TrazabilidadDTO> getTrazabilidad(
            @AuthenticationPrincipal Jwt jwt) {
        return GenericListData.<TrazabilidadDTO>builder()
                .data(certificadoService.getTrazabilidad(currentUserService.getUserIdOrUnauthorized(jwt)))
                .build();
    }

    @PatchMapping("/{estudianteId}/validar")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(
        summary = "Validar certificado (coordinador)",
        description = "El coordinador valida el certificado del estudiante y cambia el estado del servicio social a Finalizado."
    )
    public GenericResponse validar(
            @Parameter(description = "UUID del estudiante a validar") @PathVariable UUID estudianteId,
            @AuthenticationPrincipal Jwt jwt) {
        String coordinadorId = currentUserService.getUsername(jwt);
        log.info("[Certificado] Validación institucional de certificado estudianteId={} por coordinador={}",
                estudianteId, coordinadorId);
        certificadoService.validarCertificado(estudianteId, coordinadorId);
        return GenericResponse.builder().mensaje("Certificado validado exitosamente").build();
    }

}