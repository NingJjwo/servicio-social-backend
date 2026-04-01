package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.service.MunicipioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/municipios")
@RequiredArgsConstructor
public class MunicipioController {

    private final MunicipioService service;

    @GetMapping
    public ResponseEntity<List<Municipio>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Municipio> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/departamento/{departamentoId}")
    public ResponseEntity<List<Municipio>> findByDepartamento(@PathVariable UUID departamentoId) {
        return ResponseEntity.ok(service.findByDepartamentoId(departamentoId));
    }

    @PostMapping
    public ResponseEntity<Municipio> create(@RequestBody Municipio entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Municipio> update(@PathVariable UUID id, @RequestBody Municipio entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
