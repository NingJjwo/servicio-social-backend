package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaFilterDTO;
import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaResponseDTO;
import com.mgj.servicio_social.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasRole('Admin')")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    // RF-5: Si un usuario no Admin intenta acceder, Spring Security rechaza
    // ANTES de llegar aquí. El @ExceptionHandler captura y lo registra en logs.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<String> handleAccessDenied(AccessDeniedException ex, Authentication auth) {
        String usuario = (auth != null) ? auth.getName() : "ANÓNIMO";
        log.warn("[AUDITORIA-SEGURIDAD] Intento de acceso no autorizado a /api/auditoria por usuario='{}'", usuario);
        return ResponseEntity.status(403).body("Acceso denegado: no tiene los permisos necesarios.");
    }

    /**
     * GET /api/auditoria
     * Listado paginado de todos los registros de auditoría.
     * RF-1: línea de tiempo con usuario, fecha/hora, campo cambiado.
     */
    @GetMapping
    public ResponseEntity<Page<AuditoriaResponseDTO>> listar(
            @PageableDefault(size = 20, sort = "fecha") Pageable pageable) {
        return ResponseEntity.ok(auditoriaService.findAll(pageable));
    }

    /**
     * GET /api/auditoria/filtrar
     * Filtrado por tipo de cambio, usuario y rango de fechas.
     * RF-2: buscar por creación, edición, eliminación, cambio de estado o rol.
     */
    @GetMapping("/filtrar")
    public ResponseEntity<Page<AuditoriaResponseDTO>> filtrar(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta,
            @PageableDefault(size = 20, sort = "fecha") Pageable pageable) {

        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        return ResponseEntity.ok(auditoriaService.findByFiltros(filtros, pageable));
    }

    /**
     * GET /api/auditoria/{id}
     * Detalle de un registro específico de auditoría.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AuditoriaResponseDTO> obtener(@PathVariable UUID id) {
        return ResponseEntity.ok(auditoriaService.findById(id));
    }

    /**
     * GET /api/auditoria/usuario/{idUsuario}
     * Historial completo de acciones de un usuario específico.
     * RF-1: trazabilidad por usuario.
     */
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<AuditoriaResponseDTO>> porUsuario(@PathVariable UUID idUsuario) {
        return ResponseEntity.ok(auditoriaService.findByUsuario(idUsuario));
    }

    /**
     * POST /api/auditoria/{id}/revertir
     * Registra la solicitud de reversión de un cambio crítico.
     * RF-3: revertir cambios con registro de la acción en auditoría.
     */
    @PostMapping("/{id}/revertir")
    public ResponseEntity<AuditoriaResponseDTO> revertir(@PathVariable UUID id) {
        return ResponseEntity.ok(auditoriaService.revertir(id));
    }

    /**
     * GET /api/auditoria/exportar/pdf
     * Exporta el historial en PDF inmutable con hash SHA-256.
     * RF-4: reporte para auditoría externa.
     */
    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta) {

        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        byte[] pdf = auditoriaService.exportarPdf(filtros);

        String filename = "auditoria_" + LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    /**
     * GET /api/auditoria/exportar/excel
     * Exporta el historial en formato Excel.
     * RF-4 complementario.
     */
    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta) throws IOException {

        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        byte[] excel = auditoriaService.exportarExcel(filtros);

        String filename = "auditoria_" + LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }
}
