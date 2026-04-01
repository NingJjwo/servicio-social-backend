package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.service.MunicipioService;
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
@RequestMapping("/api/municipios")
@RequiredArgsConstructor
@Tag(name = "Ubicación Geográfica: Municipios", description = "Base de datos y catálogo de todos los municipios configurados para ubicar entidades")
public class MunicipioController {

    private final MunicipioService service;

    @Operation(summary = "Ver catálogo de municipios", description = "Retorna de manera exhaustiva todo el listado de municipios cargado en el sistema.")
    @GetMapping
    public ResponseEntity<List<Municipio>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Ubicar municipio por ID", description = "Busca localmente un municipio individual basándose en su código o UUID estructurado.")
    @GetMapping("/{id}")
    public ResponseEntity<Municipio> findById(@Parameter(description = "Identificador único asignado al municipio") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Municipios por filtro departamental", description = "Trae un arreglo filtrado devolviendo únicamente los municipios contenidos en ese departamento.")
    @GetMapping("/departamento/{departamentoId}")
    public ResponseEntity<List<Municipio>> findByDepartamento(@Parameter(description = "ID del departamento padre") @PathVariable UUID departamentoId) {
        return ResponseEntity.ok(service.findByDepartamentoId(departamentoId));
    }

    @Operation(summary = "Dar de alta un nuevo municipio", description = "Suma una ubicación geográfica nueva de trabajo vinculada a un departamento.")
    @PostMapping
    public ResponseEntity<Municipio> create(@RequestBody Municipio entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Ajustar datos municipales", description = "Corrige la información de un municipio previamente creado.")
    @PutMapping("/{id}")
    public ResponseEntity<Municipio> update(
            @Parameter(description = "UUID referencial del municipio") @PathVariable UUID id, 
            @RequestBody Municipio entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Borrar municipio de los registros", description = "Remueve permanentemente un municipio de la arquitectura de ubicaciones.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "UUID referencial del municipio") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
