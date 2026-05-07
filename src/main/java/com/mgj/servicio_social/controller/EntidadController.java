package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.EntidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/entidades")
@RequiredArgsConstructor
@Tag(name = "Entidades Generales", description = "Gestión de las instituciones educativas y de servicio social (receptores/emisores)")
public class EntidadController {

    private final EntidadService service;

    @Operation(summary = "Consultar directorio de entidades", description = "Devuelve una lista comprensiva de todas las instituciones y organizaciones inscritas.")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findAll() {
        List<Entidad> entidades = service.findAll();
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
    }

    @Operation(summary = "Ver detalles de entidad", description = "Recupera la información completa (NIT, perfil, contactos) de una entidad.")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findById(@Parameter(description = "UUID base de la entidad") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Entidades por municipio", description = "Filtra el listado de organizaciones según su ubicación en un municipio.")
    @GetMapping("/municipio/{municipioId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByMunicipio(@Parameter(description = "UUID del municipio") @PathVariable UUID municipioId) {
        List<Entidad> entidades = service.findByMunicipioId(municipioId);
        return ResponseEntity.ok(GenericListData.<Entidad>builder().data(entidades).build());
    }

    @Operation(summary = "Registrar o enlazar entidad", description = "Crea un registro formal para una nueva universidad o centro asociado.")
    @PostMapping
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> create(@RequestBody Entidad entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Modificar información institucional", description = "Actualiza los datos administrativos (NIT, teléfono, perfiles) de la entidad seleccionada.")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "El UUID identificador de la entidad a modificar") @PathVariable UUID id, 
            @RequestBody Entidad entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Deshabilitar o borrar entidad", description = "Elimina o inactiva institucionalmente el registro de una entidad del padrón general.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> delete(@Parameter(description = "UUID de la entidad a eliminar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Entidad eliminada exitosamente").build());
    }
}
