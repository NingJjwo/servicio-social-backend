package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import com.mgj.servicio_social.service.EntidadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/entidades")
@RequiredArgsConstructor
@Tag(name = "Entidades Generales", description = "Gestión de las instituciones educativas y de servicio social (receptores/emisores)")
public class EntidadController {

    private final EntidadService service;

    @Operation(summary = "Consultar directorio de entidades")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findAll() {
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(service.findAll()).build());
    }

    @Operation(summary = "Ver detalles de entidad")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Entidades por municipio")
    @GetMapping("/municipio/{municipioId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByMunicipio(@PathVariable UUID municipioId) {
        return ResponseEntity
                .ok(GenericListData.<Entidad>builder().data(service.findByMunicipioId(municipioId)).build());
    }

    @Operation(summary = "Filtrar entidades por tipo")
    @GetMapping("/tipo/{tipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByTipo(
            @Parameter(description = "Tipo de entidad") @PathVariable String tipo) {
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(service.findByTipo(tipo)).build());
    }

    @Operation(summary = "Filtrar entidades excluyendo un tipo")
    @GetMapping("/no-tipo/{tipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByTipoNot(
            @Parameter(description = "Tipo a excluir") @PathVariable String tipo) {
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(service.findByTipoNot(tipo)).build());
    }

    @Operation(summary = "Listar entidades pendientes de validación")
    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> findPendientes() {
        return ResponseEntity.ok(GenericListData.<Entidad>builder()
                .data(service.findByEstado(EstadoEntidad.PENDIENTE_VALIDACION)).build());
    }

    @Operation(summary = "Registrar o enlazar entidad")
    @PostMapping
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin', 'Entidad')")
    public ResponseEntity<ModeloGenerico> create(@RequestBody Entidad entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Aprobar registro de entidad")
    @PostMapping("/{id}/aprobar")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> aprobar(@PathVariable UUID id) {
        return ResponseEntity.ok(service.aprobar(id));
    }

    @Operation(summary = "Rechazar registro de entidad")
    @PostMapping("/{id}/rechazar")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> rechazar(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        String motivo = body.getOrDefault("motivo", "No especificado");
        return ResponseEntity.ok(service.rechazar(id, motivo));
    }

    @Operation(summary = "Suspender acceso de entidad")
    @PostMapping("/{id}/suspender")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> suspender(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        String motivo = body.getOrDefault("motivo", "Incumplimiento de normas");
        return ResponseEntity.ok(service.suspender(id, motivo));
    }

    @Operation(summary = "Reactivar acceso de entidad")
    @PostMapping("/{id}/reactivar")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> reactivar(@PathVariable UUID id) {
        return ResponseEntity.ok(service.reactivar(id));
    }

    @Operation(summary = "Modificar información institucional")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> update(@PathVariable UUID id, @RequestBody Entidad entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Deshabilitar o borrar entidad")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Entidad eliminada exitosamente").build());
    }

    @Operation(summary = "Subir o actualizar imagen de la entidad", description = "Guarda la imagen de la entidad en el servidor y actualiza la URL en el registro.")
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin', 'Entidad')")
    public ResponseEntity<ModeloGenerico> guardarImagen(
            @Parameter(description = "ID de la entidad") @PathVariable UUID id,
            @Parameter(description = "Archivo de imagen") @RequestParam(value = "file", required = false) MultipartFile file,
            @Parameter(description = "Archivo de imagen (alias)") @RequestParam(value = "imagen", required = false) MultipartFile imagen,
            @Parameter(description = "Archivo de imagen (alias)") @RequestParam(value = "image", required = false) MultipartFile image) {
        MultipartFile targetFile = file != null ? file : (imagen != null ? imagen : image);
        if (targetFile == null || targetFile.isEmpty()) {
            throw new BadRequestException("Debe proporcionar un archivo de imagen válido.");
        }
        return ResponseEntity.ok(service.guardarImagen(id, targetFile));
    }
}