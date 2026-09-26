package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ofertaDTO.OfertaRequestDTO;
import com.mgj.servicio_social.dto.ofertaDTO.OfertaResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.OfertaEntidadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/ofertas-entidad")
@RequiredArgsConstructor
@Tag(name = "Ofertas de Servicio", description = "Gestión de las plazas y cupos ofertados por las entidades para los estudiantes")
public class OfertaEntidadController {

    private final OfertaEntidadService service;

    @Operation(summary = "Ver todas las ofertas vigentes e históricas", description = "Captura el directorio absoluto de todos los cupos y descripciones de las ofertas listadas globalmente.")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findAll() {
        return ResponseEntity.ok(GenericListData.<OfertaResponseDTO>builder().data(service.findAll()).build());
    }

    @Operation(summary = "Analizar detalles de oferta", description = "Visualiza cupos, fechas permitidas y perfil buscado en una oferta concreta.")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "Identificador propio de la oferta") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Agrupar ofertas por entidad", description = "Facilita ver todas las plazas laborales e investigativas que tiene abiertas una entidad de servicio social específica.")
    @GetMapping("/entidad-ss/{entidadId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByEntidadSs(
            @Parameter(description = "UUID referencial del centro o empresa") @PathVariable UUID entidadId) {
        return ResponseEntity.ok(GenericListData.<OfertaResponseDTO>builder().data(service.findByEntidadSsId(entidadId)).build());
    }

    @Operation(summary = "Crear una nueva oferta", description = "Abre un nuevo conjunto de cupos detallando un flujo formativo con fechas definidas mediante la entidad emisora.")
    @PostMapping
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> create(@Valid @RequestBody OfertaRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Reestructurar oferta", description = "Edita los cupos remanentes, la narrativa de la oferta o los periodos de habilitación previamente pactados.")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "ID UUID referencial a reestructurar") @PathVariable UUID id,
            @Valid @RequestBody OfertaRequestDTO dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    @Operation(summary = "Retirar oferta del portafolio", description = "Si ya no se requieren practicantes o fue un error, borra drásticamente la oferta disponible de la base activa.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> delete(
            @Parameter(description = "UUID exacto de la directiva/oferta descartada") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Oferta eliminada exitosamente").build());
    }
}