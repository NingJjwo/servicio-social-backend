package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadRequestDTO;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.ActividadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
@RequestMapping("/api/actividades")
@RequiredArgsConstructor
@Tag(name = "Actividades", description = "Gestión de las actividades específicas creadas bajo una Oferta de Servicio Social")
public class ActividadController {

    private final ActividadService service;

    @Operation(summary = "Consultar todas las actividades", description = "Devuelve las actividades visibles para el usuario autenticado: las de su entidad receptora cuando tiene una, o el catálogo completo para un Admin.")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public GenericListData<Actividad> findAll(JwtAuthenticationToken token) {
        return GenericListData.<Actividad>builder().data(service.findAll(token)).build();
    }

    @Operation(summary = "Buscar actividad por ID", description = "Obtiene los detalles específicos de una actividad mediante su identificador único (UUID).")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public Actividad findById(@Parameter(description = "Identificador de la actividad") @PathVariable UUID id, JwtAuthenticationToken token) {
        return service.findById(id, token);
    }

    @Operation(summary = "Listar actividades por oferta", description = "Recupera todas las actividades asociadas a una Oferta de Servicio Social en particular. Estudiantes solo pueden acceder si tienen una postulación activa a esa oferta.")
    @GetMapping("/oferta/{ofertaId}")
    @PreAuthorize("isAuthenticated()")
    public GenericListData<Actividad> findByOfertaEntidad(@Parameter(description = "Identificador de la oferta") @PathVariable UUID ofertaId,
            JwtAuthenticationToken token) {
        return GenericListData.<Actividad>builder().data(service.findByOfertaEntidadId(ofertaId, token)).build();
    }

    @Operation(summary = "Registrar nueva actividad", description = "Crea una nueva actividad asignada a una oferta existente.")
    @PostMapping
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<Actividad> create(@Valid @RequestBody ActividadRequestDTO dto, JwtAuthenticationToken token) {
        return new ResponseEntity<>(service.save(dto, token), HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar actividad", description = "Modifica los detalles (título, fechas, descripción) de una actividad existente.")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public Actividad update(@Parameter(description = "Identificador de la actividad a modificar") @PathVariable UUID id,
            @Valid @RequestBody ActividadRequestDTO dto, JwtAuthenticationToken token) {
        return service.update(id, dto, token);
    }

    @Operation(summary = "Eliminar actividad", description = "Elimina permanentemente una actividad del registro.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public GenericResponse delete(@Parameter(description = "Identificador de la actividad a eliminar") @PathVariable UUID id,
            JwtAuthenticationToken token) {
        service.delete(id, token);
        return GenericResponse.builder().mensaje("Actividad eliminada exitosamente").build();
    }
}