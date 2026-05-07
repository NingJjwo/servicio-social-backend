package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ConvenioService;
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
@RequestMapping("/api/convenios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
@Tag(name = "Convenios Interinstitucionales", description = "Administración de convenios en firme entre la universidad y las entidades de servicio social")
public class ConvenioController {

    private final ConvenioService service;

    @Operation(summary = "Listado global de convenios", description = "Recupera absolutamente todos los convenios almacenados en la plataforma.")
    @GetMapping
    public ResponseEntity<ModeloGenerico> findAll() {
        List<Convenio> convenios = service.findAll();
        return ResponseEntity.ok(GenericListData.<Convenio>builder().data(convenios).build());
    }

    @Operation(summary = "Detalle del convenio", description = "Devuelve el contrato y las fechas clave basado en el cruce de entidades y su ID principal.")
    @GetMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "Identificador interno del convenio") @PathVariable UUID id,
            @Parameter(description = "ID de la entidad educativa") @PathVariable UUID idEntEdu,
            @Parameter(description = "ID de la entidad receptora") @PathVariable UUID idEntSs) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        return ResponseEntity.ok(service.findById(convenioId));
    }

    @Operation(summary = "Convenios por universidad", description = "Busca los convenios asociados a una entidad educativa en específico.")
    @GetMapping("/entidad-educativa/{entidadId}")
    public ResponseEntity<ModeloGenerico> findByEntidadEducativa(@Parameter(description = "UUID de la entidad educativa") @PathVariable UUID entidadId) {
        List<Convenio> convenios = service.findByEntidadEducativaId(entidadId);
        return ResponseEntity.ok(GenericListData.<Convenio>builder().data(convenios).build());
    }

    @Operation(summary = "Convenios por entidad de servicio", description = "Busca todos los contratos activos asociados a un centro de práctica.")
    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<ModeloGenerico> findByEntidadSs(@Parameter(description = "UUID de la entidad de práctica") @PathVariable UUID entidadId) {
        List<Convenio> convenios = service.findByEntidadSsId(entidadId);
        return ResponseEntity.ok(GenericListData.<Convenio>builder().data(convenios).build());
    }

    @Operation(summary = "Formalizar nuevo convenio", description = "Genera un registro oficial habilitando ofertas entre la universidad y la entidad.")
    @PostMapping
    public ResponseEntity<ModeloGenerico> create(@RequestBody Convenio entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar términos", description = "Modifica fechas, identificadores de contratos y estado activo de un acuerdo vigente.")
    @PutMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "Identificador interno") @PathVariable UUID id,
            @Parameter(description = "ID de la entidad educativa") @PathVariable UUID idEntEdu,
            @Parameter(description = "ID de la entidad receptora") @PathVariable UUID idEntSs,
            @RequestBody Convenio entity) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        return ResponseEntity.ok(service.update(convenioId, entity));
    }

    @Operation(summary = "Eliminar convenio", description = "Borra lógicamente o físicamente un acuerdo establecido en la base de datos.")
    @DeleteMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<ModeloGenerico> delete(
            @Parameter(description = "Identificador interno") @PathVariable UUID id,
            @Parameter(description = "ID de la entidad educativa") @PathVariable UUID idEntEdu,
            @Parameter(description = "ID de la entidad receptora") @PathVariable UUID idEntSs) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        service.delete(convenioId);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Convenio eliminado exitosamente").build());
    }
}
