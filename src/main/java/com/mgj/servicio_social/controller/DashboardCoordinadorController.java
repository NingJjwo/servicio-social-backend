package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.dashboard.ConfiguracionRequestDTO;
import com.mgj.servicio_social.dto.dashboard.DetalleEstudianteDTO;
import com.mgj.servicio_social.dto.dashboard.EstadisticasDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.SeguimientoEstudianteDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.CurrentUserService;
import com.mgj.servicio_social.service.DashboardService;

import jakarta.validation.Valid;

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

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard/coordinador")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
public class DashboardCoordinadorController {

    private final DashboardService dashboardService;
    private final CurrentUserService currentUserService;

    @GetMapping("/resumen")
    public ResumenDashboardDTO getResumen(JwtAuthenticationToken token) {
        return dashboardService.getResumen(currentUserService.getUserId(token));
    }

    @GetMapping("/seguimiento")
    public GenericListData<SeguimientoEstudianteDTO> getSeguimiento(
            JwtAuthenticationToken token,
            @RequestParam(required = false) String grado,
            @RequestParam(required = false) String busqueda) {
        return GenericListData.<SeguimientoEstudianteDTO>builder()
                .data(dashboardService.getSeguimiento(currentUserService.getUserId(token), grado, busqueda))
                .build();
    }

    @GetMapping("/estadisticas")
    public EstadisticasDashboardDTO getEstadisticas(JwtAuthenticationToken token) {
        return dashboardService.getEstadisticas(currentUserService.getUserId(token));
    }

    @GetMapping("/estudiante/{id}/detalle")
    public DetalleEstudianteDTO getDetalleEstudiante(
            @PathVariable UUID id,
            JwtAuthenticationToken token) {
        return dashboardService.getDetalleEstudianteDeInstitucion(id, currentUserService.getUserId(token));
    }

    @PutMapping("/configuracion")
    public GenericResponse updateConfiguracion(
            JwtAuthenticationToken token,
            @Valid @RequestBody ConfiguracionRequestDTO request) {
        dashboardService.updateMetaHoras(currentUserService.getUserId(token), request.metaHoras());
        return GenericResponse.builder().mensaje("Configuración actualizada").build();
    }

    @GetMapping("/reporte/excel")
    public ResponseEntity<byte[]> exportExcel(JwtAuthenticationToken token) {
        byte[] content = dashboardService.exportExcel(currentUserService.getUserId(token));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reporte_seguimiento.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @GetMapping("/reporte/pdf")
    public ResponseEntity<byte[]> exportPdf(JwtAuthenticationToken token) {
        byte[] content = dashboardService.exportPdf(currentUserService.getUserId(token));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reporte_seguimiento.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }
}