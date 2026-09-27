package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.tipoIdentificacion.TipoIdentificacionRequest;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.service.TipoIdentificacionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/tipos-identificacion")
@RequiredArgsConstructor
@Tag(name = "Tipos de Identificación", description = "Catálogo unificado de documentos de identidad civil soportados por el sistema")
public class TipoIdentificacionController {

    private final TipoIdentificacionService service;

    @Operation(summary = "Ver tipos de documentos", description = "Suministra todos los tipos de formato civil (ej., Cédula de Ciudadanía, Pasaporte, etc.) registrados en el catálogo.")
    @GetMapping
    public ResponseEntity<ModeloGenerico> findAll() {
        return ResponseEntity.ok(GenericListData.<TipoIdentificacion>builder().data(service.findAll()).build());
    }

    @Operation(summary = "Obtener formato exacto", description = "Busca la definición detallada de un tipo de identificación dado un UUID.")
    @GetMapping("/{id}")
    public ResponseEntity<ModeloGenerico> findById(@Parameter(description = "UUID codificador del formato") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Insertar nuevo tipo documental", description = "Añade a la lista paramétrica un nuevo tipo jurídico de documento de identidad.")
    @PostMapping
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> create(@Valid @RequestBody TipoIdentificacionRequest request) {
        return new ResponseEntity<>(service.save(request), HttpStatus.CREATED);
    }

    @Operation(summary = "Modificar tipo de documento", description = "Corrige la etiqueta descriptiva o metadatos de un formato ya existente.")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "UUID codificador del formato") @PathVariable UUID id,
            @Valid @RequestBody TipoIdentificacionRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @Operation(summary = "Borrar formato configurado", description = "Suprime la categoría del documento permanentemente del diccionario paramétrico.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> delete(@Parameter(description = "UUID referencial a eliminar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Tipo de identificación eliminado exitosamente").build());
    }
}