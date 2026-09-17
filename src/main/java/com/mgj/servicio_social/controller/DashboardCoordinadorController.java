package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.DetalleEstudianteDTO;
import com.mgj.servicio_social.dto.dashboard.EstadisticasDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.SeguimientoEstudianteDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.DashboardService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
    public ResumenDashboardDTO getResumen(JwtAuthenticationToken token) {
        return dashboardService.getResumen(getEntidadEduId(token), getUsuarioId(token));
    }

    @GetMapping("/seguimiento")
    public GenericListData<SeguimientoEstudianteDTO> getSeguimiento(
            JwtAuthenticationToken token,
            @RequestParam(required = false) String grado,
            @RequestParam(required = false) String busqueda) {
        List<SeguimientoEstudianteDTO> list = dashboardService.getSeguimiento(getEntidadEduId(token), getUsuarioId(token), grado, busqueda);
        return GenericListData.<SeguimientoEstudianteDTO>builder().data(list).build();
    }

    @GetMapping("/estadisticas")
    public EstadisticasDashboardDTO getEstadisticas(JwtAuthenticationToken token) {
        return dashboardService.getEstadisticas(getEntidadEduId(token));
    }

    @GetMapping("/estudiante/{id}/detalle")
    public DetalleEstudianteDTO getDetalleEstudiante(@PathVariable UUID id) {
        return dashboardService.getDetalleEstudiante(id);
    }

    @PutMapping("/configuracion")
    public GenericResponse updateConfiguracion(JwtAuthenticationToken token, @RequestBody Map<String, String> config) {
        if (config.containsKey("meta_horas")) {
            dashboardService.updateMetaHoras(getEntidadEduId(token), config.get("meta_horas"));
            return GenericResponse.builder().mensaje("Configuración actualizada").build();
        }
        throw new BadRequestException("Falta el parámetro meta_horas en la configuración");
    }

    @GetMapping("/reporte/excel")
    public ResponseEntity<byte[]> exportExcel(JwtAuthenticationToken token) {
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
