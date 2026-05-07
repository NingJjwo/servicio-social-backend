package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.privacy.ConsentimientoRequestDTO;
import com.mgj.servicio_social.dto.privacy.SolicitudAccionDTO;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.PoliticaPrivacidad;
import com.mgj.servicio_social.service.PrivacyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/privacidad")
@RequiredArgsConstructor
@Tag(name = "Privacidad y Datos", description = "HUSSO-24: Gestión de políticas de privacidad y derechos ARCO (Ley 1581)")
public class PrivacyController {

    private final PrivacyService privacyService;

    @GetMapping("/politica/actual")
    @Operation(summary = "Obtener política de privacidad vigente")
    @PreAuthorize("permitAll()")
    public ResponseEntity<ModeloGenerico> getPoliticaActual() {
        return ResponseEntity.ok(privacyService.getPoliticaActual());
    }

    @GetMapping("/necesita-aceptacion")
    @Operation(summary = "Verificar si el usuario requiere re-aceptar términos por actualización")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> necesitaReaceptacion(@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = extraerUsuarioId(jwt);
        boolean necesita = privacyService.necesitaReaceptacion(usuarioId);
        return ResponseEntity.ok(GenericData.<Boolean>builder().data(necesita).build());
    }

    @PostMapping("/consentimiento")
    @Operation(summary = "Registrar aceptación de política de privacidad")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> registrarConsentimiento(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ConsentimientoRequestDTO request,
            HttpServletRequest httpRequest) {
        
        UUID usuarioId = extraerUsuarioId(jwt);
        String ip = httpRequest.getRemoteAddr();
        
        privacyService.registrarConsentimiento(
            usuarioId, 
            request.idPolitica(), 
            request.esMenor(), 
            request.acudienteNombre(), 
            ip
        );
        
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Consentimiento registrado exitosamente").build());
    }

    @GetMapping("/mis-datos")
    @Operation(summary = "Descargar reporte de datos personales almacenados (CI-2)")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> descargarReporte(@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = extraerUsuarioId(jwt);
        Map<String, Object> reporte = privacyService.generarReporteDatos(usuarioId);
        return ResponseEntity.ok(GenericData.<Map<String, Object>>builder().data(reporte).build());
    }

    @PostMapping("/solicitar-accion")
    @Operation(summary = "Solicitar rectificación o eliminación de datos (CI-3)")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> solicitarAccion(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody SolicitudAccionDTO request) {
        
        UUID usuarioId = extraerUsuarioId(jwt);
        privacyService.solicitarAccion(usuarioId, request.accion(), request.detalle());
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Solicitud enviada al oficial de privacidad").build());
    }

    private UUID extraerUsuarioId(Jwt jwt) {
        if (jwt == null) {
            log.error("[PrivacyController] JWT is null");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token no proporcionado.");
        }
        String ssId = jwt.getClaimAsString("ss-id");
        if (ssId == null) {
            log.warn("[PrivacyController] Claim 'ss-id' no encontrado en el token para el usuario {}", jwt.getSubject());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identificador de usuario no encontrado en el token.");
        }
        try {
            return UUID.fromString(ssId);
        } catch (IllegalArgumentException e) {
            log.error("[PrivacyController] 'ss-id' no es un UUID válido: {}", ssId);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID de usuario inválido.");
        }
    }
}
