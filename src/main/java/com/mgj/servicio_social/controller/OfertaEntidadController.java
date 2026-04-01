package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.service.OfertaEntidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ofertas")
@RequiredArgsConstructor
public class OfertaEntidadController {

    private final OfertaEntidadService service;

    @GetMapping
    public ResponseEntity<List<OfertaEntidad>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OfertaEntidad> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<List<OfertaEntidad>> findByEntidadSs(@PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadSsId(entidadId));
    }

    @PostMapping
    public ResponseEntity<OfertaEntidad> create(@RequestBody OfertaEntidad entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<OfertaEntidad> update(@PathVariable UUID id, @RequestBody OfertaEntidad entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
