package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService service;

    @GetMapping
    public ResponseEntity<List<Usuario>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Usuario> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/correo/{correo}")
    public ResponseEntity<Usuario> findByCorreo(@PathVariable String correo) {
        return ResponseEntity.ok(service.findByCorreo(correo));
    }

    @GetMapping("/entidad-educativa/{entidadId}")
    public ResponseEntity<List<Usuario>> findByEntidadEducativa(@PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadEducativaId(entidadId));
    }

    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<List<Usuario>> findByEntidadSs(@PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadSsId(entidadId));
    }

    @PostMapping
    public ResponseEntity<Usuario> create(@RequestBody Usuario entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Usuario> update(@PathVariable UUID id, @RequestBody Usuario entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
