package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.service.EntidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/entidades")
@RequiredArgsConstructor
public class EntidadController {

    private final EntidadService service;

    @GetMapping
    public ResponseEntity<List<Entidad>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Entidad> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/municipio/{municipioId}")
    public ResponseEntity<List<Entidad>> findByMunicipio(@PathVariable UUID municipioId) {
        return ResponseEntity.ok(service.findByMunicipioId(municipioId));
    }

    @PostMapping
    public ResponseEntity<Entidad> create(@RequestBody Entidad entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Entidad> update(@PathVariable UUID id, @RequestBody Entidad entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
