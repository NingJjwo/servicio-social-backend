package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.service.TipoIdentificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tipos-identificacion")
@RequiredArgsConstructor
public class TipoIdentificacionController {

    private final TipoIdentificacionService service;

    @GetMapping
    public ResponseEntity<List<TipoIdentificacion>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TipoIdentificacion> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<TipoIdentificacion> create(@RequestBody TipoIdentificacion entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TipoIdentificacion> update(@PathVariable UUID id, @RequestBody TipoIdentificacion entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
