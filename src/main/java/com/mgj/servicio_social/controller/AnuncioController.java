package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.anuncio.AnuncioRequest;
import com.mgj.servicio_social.dto.anuncio.AnuncioResponse;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.AnuncioService;

import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/anuncios")
@RequiredArgsConstructor
@Tag(name = "Anuncios Institucionales", description = "Gestión de comunicados segmentados")
public class AnuncioController {

    private final AnuncioService anuncioService;

    @Operation(summary = "Obtener anuncios activos según el rol del usuario")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public GenericListData<AnuncioResponse> getAnuncios() {
        return GenericListData.<AnuncioResponse>builder().data(anuncioService.getAnunciosActivos()).build();
    }

    @Operation(summary = "Listado completo de anuncios para administración")
    @GetMapping("/admin")
    @PreAuthorize("hasRole('Coordinador')")
    public GenericListData<AnuncioResponse> getAllAnunciosAdmin() {
        return GenericListData.<AnuncioResponse>builder().data(anuncioService.getAllAnunciosAdmin()).build();
    }

    @Operation(summary = "Crear un nuevo anuncio")
    @PostMapping
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<GenericData<AnuncioResponse>> crearAnuncio(@Valid @RequestBody AnuncioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GenericData.<AnuncioResponse>builder().data(anuncioService.crearAnuncio(request)).build());
    }

    @Operation(summary = "Marcar un anuncio como leído")
    @PostMapping("/{id}/leer")
    @PreAuthorize("isAuthenticated()")
    public GenericResponse marcarComoLeido(@PathVariable UUID id) {
        anuncioService.marcarComoLeido(id);
        return GenericResponse.builder().mensaje("Anuncio marcado como leído").build();
    }

    @Operation(summary = "Archivar un anuncio manualmente")
    @PutMapping("/{id}/archivar")
    @PreAuthorize("hasRole('Coordinador')")
    public GenericResponse archivar(@PathVariable UUID id) {
        anuncioService.archivarAnuncio(id);
        return GenericResponse.builder().mensaje("Anuncio archivado correctamente").build();
    }

    @Operation(summary = "Desarchivar un anuncio manualmente")
    @PutMapping("/{id}/desarchivar")
    @PreAuthorize("hasRole('Coordinador')")
    public GenericResponse desarchivar(@PathVariable UUID id) {
        anuncioService.desarchivarAnuncio(id);
        return GenericResponse.builder().mensaje("Anuncio desarchivado correctamente").build();
    }

    @Operation(summary = "Actualizar un anuncio existente")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Coordinador')")
    public GenericData<AnuncioResponse> actualizar(@PathVariable UUID id, @Valid @RequestBody AnuncioRequest request) {
        return GenericData.<AnuncioResponse>builder().data(anuncioService.actualizarAnuncio(id, request)).build();
    }

    @Operation(summary = "Eliminar un anuncio permanentemente")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Coordinador')")
    public GenericResponse eliminar(@PathVariable UUID id) {
        anuncioService.eliminarAnuncio(id);
        return GenericResponse.builder().mensaje("Anuncio eliminado correctamente").build();
    }
}