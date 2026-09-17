package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaFilterDTO;
import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.service.AuditoriaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasRole('Admin')")
@Tag(name = "Auditoría", description = "Gestión y consulta del registro de auditoría del sistema")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @Operation(summary = "Listar registros de auditoría", description = "Obtiene el listado paginado de todos los eventos de auditoría.")
    @GetMapping
    public Page<AuditoriaResponseDTO> listar(
            @PageableDefault(size = 20, sort = "fecha") Pageable pageable) {
        return auditoriaService.findAll(pageable);
    }

    @Operation(summary = "Filtrar auditoría", description = "Filtra registros por tipo de cambio, usuario y rango de fechas.")
    @GetMapping("/filtrar")
    public Page<AuditoriaResponseDTO> filtrar(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta,
            @PageableDefault(size = 20, sort = "fecha") Pageable pageable) {
        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        return auditoriaService.findByFiltros(filtros, pageable);
    }

    @Operation(summary = "Obtener detalle de auditoría", description = "Obtiene el detalle de un registro específico por su identificador.")
    @GetMapping("/{id}")
    public AuditoriaResponseDTO obtener(@PathVariable UUID id) {
        return auditoriaService.findById(id);
    }

    @Operation(summary = "Listar auditoría por usuario", description = "Obtiene el historial completo de eventos de un usuario específico.")
    @GetMapping("/usuario/{idUsuario}")
    public GenericListData<AuditoriaResponseDTO> porUsuario(@PathVariable UUID idUsuario) {
        return GenericListData.<AuditoriaResponseDTO>builder().data(auditoriaService.findByUsuario(idUsuario)).build();
    }

    @Operation(summary = "Revertir cambio", description = "Registra una entrada de reversión sobre un registro de auditoría.")
    @PostMapping("/{id}/revertir")
    public AuditoriaResponseDTO revertir(@PathVariable UUID id) {
        return auditoriaService.revertir(id);
    }

    @Operation(summary = "Exportar auditoría en PDF", description = "Genera y descarga el reporte de auditoría en formato PDF.")
    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta) {
        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        byte[] pdf = auditoriaService.exportarPdf(filtros);
        String filename = "auditoria_" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @Operation(summary = "Exportar auditoría en Excel", description = "Genera y descarga el reporte de auditoría en formato Excel.")
    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) String tipoCambio,
            @RequestParam(required = false) UUID idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHasta) throws IOException {
        AuditoriaFilterDTO filtros = new AuditoriaFilterDTO(tipoCambio, idUsuario, fechaDesde, fechaHasta);
        byte[] excel = auditoriaService.exportarExcel(filtros);
        String filename = "auditoria_" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }
}
