package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadRequestDTO;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ActividadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/actividades")
@RequiredArgsConstructor
@Tag(name = "Actividades", description = "Gestión de las actividades específicas creadas bajo una Oferta de Servicio Social")
public class ActividadController {

    private final ActividadService service;

    @Operation(summary = "Consultar todas las actividades", description = "Devuelve el catálogo completo de actividades sin filtros.")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findAll() {
        List<Actividad> actividades = service.findAll();
        return ResponseEntity.ok(GenericListData.<Actividad>builder().data(actividades).build());
    }

    @Operation(summary = "Buscar actividad por ID", description = "Obtiene los detalles específicos de una actividad mediante su identificador único (UUID).")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findById(@Parameter(description = "Identificador de la actividad") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Listar actividades por oferta", description = "Recupera todas las actividades asociadas a una Oferta de Servicio Social en particular.")
    @GetMapping("/oferta/{ofertaId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByOfertaEntidad(@Parameter(description = "Identificador de la oferta") @PathVariable UUID ofertaId) {
        List<Actividad> actividades = service.findByOfertaEntidadId(ofertaId);
        return ResponseEntity.ok(GenericListData.<Actividad>builder().data(actividades).build());
    }

    @Operation(summary = "Registrar nueva actividad", description = "Crea una nueva actividad asignada a una oferta existente.")
    @PostMapping
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> create(@Valid @RequestBody ActividadRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar actividad", description = "Modifica los detalles (título, fechas, descripción) de una actividad existente.")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "Identificador de la actividad a modificar") @PathVariable UUID id, 
            @Valid @RequestBody ActividadRequestDTO dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    @Operation(summary = "Eliminar actividad", description = "Elimina permanentemente una actividad del registro.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> delete(@Parameter(description = "Identificador de la actividad a eliminar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Actividad eliminada exitosamente").build());
    }
}