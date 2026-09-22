package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.convenioDTO.ConvenioDetalleDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioRequestDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioResumenDTO;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.ConvenioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/convenios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
@Tag(name = "Convenios Interinstitucionales", description = "Administración de convenios en firme entre la universidad y las entidades de servicio social")
public class ConvenioController {

    private final ConvenioService service;

    @Operation(summary = "Listado de convenios con estado", description = "Retorna todos los convenios con estado calculado (ACTIVO, POR_RENOVAR, VENCIDO).")
    @GetMapping("/resumen")
    public GenericListData<ConvenioResumenDTO> findAllResumen() {
        return GenericListData.<ConvenioResumenDTO>builder().data(service.findAllConResumen()).build();
    }

    @Operation(summary = "Convenios por entidad educativa")
    @GetMapping("/entidad-educativa/{entidadId}/resumen")
    public GenericListData<ConvenioResumenDTO> findByEntidadEducativa(
            @Parameter(description = "UUID de la entidad educativa") @PathVariable UUID entidadId) {
        return GenericListData.<ConvenioResumenDTO>builder().data(service.findByEntidadEducativaId(entidadId)).build();
    }

    @Operation(summary = "Convenios por entidad receptora")
    @GetMapping("/entidad-ss/{entidadId}/resumen")
    public GenericListData<ConvenioResumenDTO> findByEntidadSs(
            @Parameter(description = "UUID de la entidad receptora") @PathVariable UUID entidadId) {
        return GenericListData.<ConvenioResumenDTO>builder().data(service.findByEntidadSsId(entidadId)).build();
    }

    @Operation(summary = "Detalle del convenio con datos de contacto", description = "Retorna la información de contacto y responsable validado en el convenio.")
    @GetMapping("/{id}/{idEntEdu}/{idEntSs}/detalle")
    public ConvenioDetalleDTO findDetalle(
            @Parameter(description = "UUID del convenio") @PathVariable UUID id,
            @Parameter(description = "UUID de la entidad educativa") @PathVariable UUID idEntEdu,
            @Parameter(description = "UUID de la entidad receptora") @PathVariable UUID idEntSs) {
        return service.findDetalleById(new ConvenioId(id, idEntEdu, idEntSs));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar nuevo convenio", description = "Registra un nuevo convenio con URL del PDF firmado y fechas de vigencia.")
    @PostMapping(value = "/registrar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ConvenioResumenDTO registrar(
            @Valid @RequestPart("dto") ConvenioRequestDTO dto,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo) {
        return service.registrar(dto, archivo);
    }

    @Operation(summary = "Actualizar convenio existente")
    @PutMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ConvenioResumenDTO update(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs,
            @Valid @RequestBody ConvenioRequestDTO dto) {
        return service.update(new ConvenioId(id, idEntEdu, idEntSs), dto);
    }

    @Operation(summary = "Eliminar convenio")
    @DeleteMapping("/{id}/{idEntEdu}/{idEntSs}")
    public GenericResponse delete(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs) {
        service.delete(new ConvenioId(id, idEntEdu, idEntSs));
        return GenericResponse.builder().mensaje("Convenio eliminado exitosamente").build();
    }
}