package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.*;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.DashboardService;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard/coordinador")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
public class DashboardCoordinadorController {

    private final DashboardService dashboardService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping("/resumen")
    public ResponseEntity<ModeloGenerico> getResumen(JwtAuthenticationToken token) {
        return ResponseEntity.ok(dashboardService.getResumen(getEntidadEduId(token), getUsuarioId(token)));
    }

    @GetMapping("/seguimiento")
    public ResponseEntity<ModeloGenerico> getSeguimiento(
            JwtAuthenticationToken token,
            @RequestParam(required = false) String grado,
            @RequestParam(required = false) String busqueda) {
        List<SeguimientoEstudianteDTO> list = dashboardService.getSeguimiento(getEntidadEduId(token), getUsuarioId(token), grado, busqueda);
        return ResponseEntity.ok(GenericListData.<SeguimientoEstudianteDTO>builder().data(list).build());
    }

    @GetMapping("/estadisticas")
    public ResponseEntity<ModeloGenerico> getEstadisticas(JwtAuthenticationToken token) {
        return ResponseEntity.ok(dashboardService.getEstadisticas(getEntidadEduId(token)));
    }

    @GetMapping("/estudiante/{id}/detalle")
    public ResponseEntity<ModeloGenerico> getDetalleEstudiante(@PathVariable UUID id) {
        return ResponseEntity.ok(dashboardService.getDetalleEstudiante(id));
    }

    @PutMapping("/configuracion")
    public ResponseEntity<ModeloGenerico> updateConfiguracion(JwtAuthenticationToken token, @RequestBody Map<String, String> config) {
        if (config.containsKey("meta_horas")) {
            dashboardService.updateMetaHoras(getEntidadEduId(token), config.get("meta_horas"));
            return ResponseEntity.ok(GenericResponse.builder().mensaje("Configuración actualizada").build());
        }
        throw new BadRequestException("Falta el parámetro meta_horas en la configuración");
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

    private UUID getEntidadEduId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) {
            throw new BadRequestException("Token inválido: falta el claim ss-id");
        }
        
        try {
            UUID usuarioId = UUID.fromString(idUsuarioStr.toString());
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new BadRequestException("Usuario no encontrado en base de datos"));
            
            if (usuario.getEntidadEducativa() == null) {
                throw new BadRequestException("El usuario no tiene una institución educativa asignada");
            }
            
            return usuario.getEntidadEducativa().getId();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Token inválido: formato de ss-id incorrecto");
        }
    }

    private UUID getUsuarioId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) {
            throw new BadRequestException("Token inválido: falta el claim ss-id");
        }
        try {
            return UUID.fromString(idUsuarioStr.toString());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Token inválido: formato de ss-id incorrecto");
        }
    }
}
