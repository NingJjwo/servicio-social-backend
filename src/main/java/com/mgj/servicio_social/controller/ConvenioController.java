package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.convenioDTO.ConvenioDetalleDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioRequestDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioResumenDTO;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ConvenioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/convenios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
@Tag(name = "Convenios Interinstitucionales", description = "Administración de convenios en firme entre la universidad y las entidades de servicio social")
public class ConvenioController {

    private final ConvenioService service;
    private final ObjectMapper objectMapper;

    @Operation(summary = "Listado de convenios con estado", description = "CI-1: Retorna todos los convenios con estado calculado (ACTIVO, POR_RENOVAR, VENCIDO).")
    @GetMapping("/resumen")
    public ResponseEntity<ModeloGenerico> findAllResumen() {
        List<ConvenioResumenDTO> convenios = service.findAllConResumen();
        return ResponseEntity.ok(GenericListData.<ConvenioResumenDTO>builder().data(convenios).build());
    }

    @Operation(summary = "Convenios por entidad educativa")
    @GetMapping("/entidad-educativa/{entidadId}/resumen")
    public ResponseEntity<ModeloGenerico> findByEntidadEducativa(
            @Parameter(description = "UUID de la entidad educativa") @PathVariable UUID entidadId) {
        List<ConvenioResumenDTO> convenios = service.findByEntidadEducativaId(entidadId);
        return ResponseEntity.ok(GenericListData.<ConvenioResumenDTO>builder().data(convenios).build());
    }

    @Operation(summary = "Convenios por entidad receptora")
    @GetMapping("/entidad-ss/{entidadId}/resumen")
    public ResponseEntity<ModeloGenerico> findByEntidadSs(
            @Parameter(description = "UUID de la entidad receptora") @PathVariable UUID entidadId) {
        List<ConvenioResumenDTO> convenios = service.findByEntidadSsId(entidadId);
        return ResponseEntity.ok(GenericListData.<ConvenioResumenDTO>builder().data(convenios).build());
    }

    @Operation(summary = "Detalle del convenio con datos de contacto", description = "CI-5: Retorna la información de contacto y responsable validado en el convenio.")
    @GetMapping("/{id}/{idEntEdu}/{idEntSs}/detalle")
    public ResponseEntity<ModeloGenerico> findDetalle(
            @Parameter(description = "UUID del convenio") @PathVariable UUID id,
            @Parameter(description = "UUID de la entidad educativa") @PathVariable UUID idEntEdu,
            @Parameter(description = "UUID de la entidad receptora") @PathVariable UUID idEntSs) {
        ConvenioDetalleDTO detalle = service.findDetalleById(new ConvenioId(id, idEntEdu, idEntSs));
        return ResponseEntity.ok(detalle);
    }

    @Operation(summary = "Registrar nuevo convenio", description = "CI-2: Registra un nuevo convenio con URL del PDF firmado y fechas de vigencia.")
    @PostMapping(value = "/registrar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ModeloGenerico> registrar(
            @RequestParam("dto") String dtoStr,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo) throws java.io.IOException {

        ConvenioRequestDTO dto = objectMapper.readValue(dtoStr, ConvenioRequestDTO.class);
        ConvenioResumenDTO creado = service.registrar(dto, archivo);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(summary = "Actualizar convenio existente")
    @PutMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<ModeloGenerico> update(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs,
            @Valid @RequestBody ConvenioRequestDTO dto) {
        ConvenioResumenDTO actualizado = service.update(new ConvenioId(id, idEntEdu, idEntSs), dto);
        return ResponseEntity.ok(actualizado);
    }

    @Operation(summary = "Eliminar convenio")
    @DeleteMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<ModeloGenerico> delete(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs) {
        service.delete(new ConvenioId(id, idEntEdu, idEntSs));
        return ResponseEntity.ok(
                GenericResponse.builder().mensaje("Convenio eliminado exitosamente").build());
    }
}
