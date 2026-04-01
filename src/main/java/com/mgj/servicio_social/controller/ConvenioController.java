package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.service.ConvenioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/convenios")
@RequiredArgsConstructor
public class ConvenioController {

    private final ConvenioService service;

    @GetMapping
    public ResponseEntity<List<Convenio>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<Convenio> findById(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        return ResponseEntity.ok(service.findById(convenioId));
    }

    @GetMapping("/entidad-educativa/{entidadId}")
    public ResponseEntity<List<Convenio>> findByEntidadEducativa(@PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadEducativaId(entidadId));
    }

    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<List<Convenio>> findByEntidadSs(@PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadSsId(entidadId));
    }

    @PostMapping
    public ResponseEntity<Convenio> create(@RequestBody Convenio entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<Convenio> update(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs,
            @RequestBody Convenio entity) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        return ResponseEntity.ok(service.update(convenioId, entity));
    }

    @DeleteMapping("/{id}/{idEntEdu}/{idEntSs}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @PathVariable UUID idEntEdu,
            @PathVariable UUID idEntSs) {
        ConvenioId convenioId = new ConvenioId(id, idEntEdu, idEntSs);
        service.delete(convenioId);
        return ResponseEntity.noContent().build();
    }
}
