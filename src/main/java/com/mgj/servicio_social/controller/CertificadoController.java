package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.dto.certificado.TrazabilidadDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.CertificadoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/certificado")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Certificado de Cumplimiento", description = "Generación y gestión del certificado de servicio social")
public class CertificadoController {

    private final CertificadoService certificadoService;

    @GetMapping("/estado")
    @Operation(
        summary = "Obtener estado del certificado",
        description = "Verifica si el estudiante autenticado cumplió la meta de horas. Siempre retorna el porcentaje de avance."
    )
    public CertificadoEstadoDTO getEstado(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = extraerEstudianteId(jwt);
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
        UUID estudianteId = extraerEstudianteId(jwt);
        String generadoPor = jwt.getClaimAsString("preferred_username");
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

    @GetMapping("/trazabilidad")
    @Operation(
        summary = "Historial de trazabilidad del certificado",
        description = "Lista todos los eventos registrados del certificado del estudiante (generación, reimpresión, validación)."
    )
    public GenericListData<TrazabilidadDTO> getTrazabilidad(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = extraerEstudianteId(jwt);
        List<TrazabilidadDTO> trazabilidad = certificadoService.getTrazabilidad(estudianteId);
        return GenericListData.<TrazabilidadDTO>builder().data(trazabilidad).build();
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
        String coordinadorId = jwt.getClaimAsString("preferred_username");
        log.info("[Certificado] Validación institucional de certificado estudianteId={} por coordinador={}",
                estudianteId, coordinadorId);
        certificadoService.validarCertificado(estudianteId, coordinadorId);
        return GenericResponse.builder().mensaje("Certificado validado exitosamente").build();
    }

    private UUID extraerEstudianteId(Jwt jwt) {
        String ssId = jwt.getClaimAsString("ss-id");
        if (ssId == null || ssId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "El token no contiene el identificador del estudiante (ss-id).");
        }
        try {
            return UUID.fromString(ssId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identificador de estudiante inválido en el token: " + ssId);
        }
    }
}
