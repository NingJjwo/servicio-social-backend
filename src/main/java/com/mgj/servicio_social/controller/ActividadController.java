package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.service.ActividadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/actividades")
@RequiredArgsConstructor
public class ActividadController {

    private final ActividadService service;

    @GetMapping
    public ResponseEntity<List<Actividad>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Actividad> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/oferta/{ofertaId}")
    public ResponseEntity<List<Actividad>> findByOfertaEntidad(@PathVariable UUID ofertaId) {
        return ResponseEntity.ok(service.findByOfertaEntidadId(ofertaId));
    }

    @PostMapping
    public ResponseEntity<Actividad> create(@RequestBody Actividad entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Actividad> update(@PathVariable UUID id, @RequestBody Actividad entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}