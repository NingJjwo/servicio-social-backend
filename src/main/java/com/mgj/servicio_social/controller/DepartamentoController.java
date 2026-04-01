package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.service.DepartamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/departamentos")
@RequiredArgsConstructor
@Tag(name = "Ubicación Geográfica: Departamentos", description = "Catálogo de los departamentos territoriales disponibles para las entidades")
public class DepartamentoController {

    private final DepartamentoService service;

    @Operation(summary = "Listar todos los departamentos", description = "Regresa la lista completa de departamentos a nivel nacional registrados en sistema.")
    @GetMapping
    public ResponseEntity<List<Departamento>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Detalle de departamento", description = "Encuentra un departamento en específico por medio de su identificador UUID.")
    @GetMapping("/{id}")
    public ResponseEntity<Departamento> findById(@Parameter(description = "Identificador interno del departamento") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Crear departamento", description = "Registra un nuevo departamento en el sistema.")
    @PostMapping
    public ResponseEntity<Departamento> create(@RequestBody Departamento entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar departamento", description = "Modifica los datos geográficos de un departamento existente.")
    @PutMapping("/{id}")
    public ResponseEntity<Departamento> update(
            @Parameter(description = "Identificador del departamento a modificar") @PathVariable UUID id, 
            @RequestBody Departamento entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Eliminar departamento", description = "Retira un departamento de los registros.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identificador del departamento a eliminar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
