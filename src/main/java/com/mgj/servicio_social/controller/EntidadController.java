package com.mgj.servicio_social.controller;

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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.Map;

@RestController
@RequestMapping("/api/entidades")
@RequiredArgsConstructor
@Tag(name = "Entidades Generales", description = "Gestión de las instituciones educativas y de servicio social (receptores/emisores)")
public class EntidadController {

    private static final Logger log = LoggerFactory.getLogger(EntidadController.class);

    private final EntidadService service;

    @Operation(summary = "Consultar directorio de entidades")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findAll() {
        List<Entidad> entidades = service.findAll();
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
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
        List<Entidad> entidades = service.findByMunicipioId(municipioId);
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
    }

    @Operation(summary = "Filtrar entidades por tipo")
    @GetMapping("/tipo/{tipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByTipo(
            @Parameter(description = "Tipo de entidad") @PathVariable String tipo) {
        List<Entidad> entidades = service.findByTipo(tipo);
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
    }

    @Operation(summary = "Filtrar entidades excluyendo un tipo")
    @GetMapping("/no-tipo/{tipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByTipoNot(
            @Parameter(description = "Tipo a excluir") @PathVariable String tipo) {
        List<Entidad> entidades = service.findByTipoNot(tipo);
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
    }

    @Operation(summary = "Listar entidades pendientes de validación")
    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('Coordinador')")
    public ResponseEntity<ModeloGenerico> findPendientes() {
        log.info("[EntidadController] findPendientes called");
        List<Entidad> entidades = service.findByEstado(EstadoEntidad.PENDIENTE_VALIDACION);
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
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
}
