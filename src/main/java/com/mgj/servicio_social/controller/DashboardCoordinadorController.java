package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.*;
import com.mgj.servicio_social.service.DashboardService;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/dashboard/coordinador")
@RequiredArgsConstructor
public class DashboardCoordinadorController {

    private final DashboardService dashboardService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping("/resumen")
    public ResponseEntity<ResumenDashboardDTO> getResumen(JwtAuthenticationToken token) {
        return ResponseEntity.ok(dashboardService.getResumen(getEntidadEduId(token), getUsuarioId(token)));
    }

    @GetMapping("/seguimiento")
    public ResponseEntity<List<SeguimientoEstudianteDTO>> getSeguimiento(
            JwtAuthenticationToken token,
            @RequestParam(required = false) String grado,
            @RequestParam(required = false) String busqueda) {
        return ResponseEntity.ok(dashboardService.getSeguimiento(getEntidadEduId(token), getUsuarioId(token), grado, busqueda));
    }

    @GetMapping("/estadisticas")
    public ResponseEntity<EstadisticasDashboardDTO> getEstadisticas(JwtAuthenticationToken token) {
        return ResponseEntity.ok(dashboardService.getEstadisticas(getEntidadEduId(token)));
    }

    @GetMapping("/estudiante/{id}/detalle")
    public ResponseEntity<DetalleEstudianteDTO> getDetalleEstudiante(@PathVariable UUID id) {
        // El detalle de estudiante podría requerir validación extra de que pertenece al mismo colegio
        return ResponseEntity.ok(dashboardService.getDetalleEstudiante(id));
    }

    @PutMapping("/configuracion")
    public ResponseEntity<Map<String, String>> updateConfiguracion(JwtAuthenticationToken token, @RequestBody Map<String, String> config) {
        if (config.containsKey("meta_horas")) {
            dashboardService.updateMetaHoras(getEntidadEduId(token), config.get("meta_horas"));
            return ResponseEntity.ok(Map.of("message", "Configuración actualizada"));
        }
        return ResponseEntity.badRequest().build();
    }

    @GetMapping("/reporte/excel")
    public ResponseEntity<byte[]> exportExcel(JwtAuthenticationToken token) throws IOException {
        byte[] content = dashboardService.exportExcel(getEntidadEduId(token), getUsuarioId(token));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reporte_seguimiento.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @GetMapping("/reporte/pdf")
    public ResponseEntity<byte[]> exportPdf(JwtAuthenticationToken token) {
        byte[] content = dashboardService.exportPdf(getEntidadEduId(token), getUsuarioId(token));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reporte_seguimiento.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }

    @ExceptionHandler(TokenClaimException.class)
    public ResponseEntity<Map<String, String>> handleTokenClaimException(TokenClaimException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }

    private UUID getEntidadEduId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) {
            throw new TokenClaimException("Token inválido: falta el claim ss-id");
        }
        
        try {
            UUID usuarioId = UUID.fromString(idUsuarioStr.toString());
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new TokenClaimException("Usuario no encontrado en base de datos"));
            
            if (usuario.getEntidadEducativa() == null) {
                throw new TokenClaimException("El usuario no tiene una institución educativa asignada");
            }
            
            return usuario.getEntidadEducativa().getId();
        } catch (IllegalArgumentException e) {
            throw new TokenClaimException("Token inválido: formato de ss-id incorrecto");
        }
    }

    private UUID getUsuarioId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) {
            throw new TokenClaimException("Token inválido: falta el claim ss-id");
        }
        try {
            return UUID.fromString(idUsuarioStr.toString());
        } catch (IllegalArgumentException e) {
            throw new TokenClaimException("Token inválido: formato de ss-id incorrecto");
        }
    }

    private static class TokenClaimException extends RuntimeException {
        public TokenClaimException(String message) {
            super(message);
        }
    }
}
