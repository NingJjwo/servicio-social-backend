package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.dto.certificado.TrazabilidadDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.CertificadoService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/certificado")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Certificado de Cumplimiento", description = "HUSSO-08: Generación y gestión del certificado de servicio social")
public class CertificadoController {

    private final CertificadoService certificadoService;

    @GetMapping("/estado")
    @Operation(
        summary = "Obtener estado del certificado",
        description = "CI-1 y CI-4: Verifica si el estudiante autenticado cumplió la meta de horas. " +
                      "Siempre retorna el porcentaje de avance."
    )
    public ResponseEntity<ModeloGenerico> getEstado(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = extraerEstudianteId(jwt);
        log.info("[HUSSO-08] /estado consultado por estudianteId={}", estudianteId);
        return ResponseEntity.ok(certificadoService.getEstado(estudianteId));
    }

    @GetMapping("/descargar")
    @Operation(
        summary = "Descargar certificado PDF",
        description = "CI-2 y CI-3: Genera el PDF del certificado con firma digital textual " +
                      "de la entidad y la institución educativa, y registra el evento."
    )
    public ResponseEntity<byte[]> descargar(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = extraerEstudianteId(jwt);
        String generadoPor = jwt.getClaimAsString("preferred_username");
        log.info("[HUSSO-08] Solicitud de descarga de certificado estudianteId={} usuario={}",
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
        description = "CI-3: Lista todos los eventos registrados del certificado del estudiante (generación, reimpresión, validación)."
    )
    public ResponseEntity<ModeloGenerico> getTrazabilidad(
            @AuthenticationPrincipal Jwt jwt) {
        UUID estudianteId = extraerEstudianteId(jwt);
        List<TrazabilidadDTO> trazabilidad = certificadoService.getTrazabilidad(estudianteId);
        return ResponseEntity.ok(GenericListData.<TrazabilidadDTO>builder().data(trazabilidad).build());
    }

    @PatchMapping("/{estudianteId}/validar")
    @PreAuthorize("hasRole('coordinador')")
    @Operation(
        summary = "Validar certificado (coordinador)",
        description = "CI-5: El coordinador valida el certificado del estudiante y cambia el estado del servicio social a Finalizado."
    )
    public ResponseEntity<ModeloGenerico> validar(
            @Parameter(description = "UUID del estudiante a validar") @PathVariable UUID estudianteId,
            @AuthenticationPrincipal Jwt jwt) {
        String coordinadorId = jwt.getClaimAsString("preferred_username");
        log.info("[HUSSO-08] Validación institucional de certificado estudianteId={} por coordinador={}",
                estudianteId, coordinadorId);
        certificadoService.validarCertificado(estudianteId, coordinadorId);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Certificado validado exitosamente").build());
    }

    private UUID extraerEstudianteId(Jwt jwt) {
        String ssId = jwt.getClaimAsString("ss-id");
        if (ssId == null || ssId.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "El token no contiene el identificador del estudiante (ss-id).");
        }
        try {
            return UUID.fromString(ssId);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Identificador de estudiante inválido en el token: " + ssId);
        }
    }
}
