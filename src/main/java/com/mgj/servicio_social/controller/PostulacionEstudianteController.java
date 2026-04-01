package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.PostulacionEstudianteId;
import com.mgj.servicio_social.service.PostulacionEstudianteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/postulaciones")
@RequiredArgsConstructor
public class PostulacionEstudianteController {

    private final PostulacionEstudianteService service;

    @GetMapping
    public ResponseEntity<List<PostulacionEstudiante>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}/{idEstudiante}/{idOfertaEntSs}")
    public ResponseEntity<PostulacionEstudiante> findById(
            @PathVariable UUID id,
            @PathVariable UUID idEstudiante,
            @PathVariable UUID idOfertaEntSs) {
        PostulacionEstudianteId compositeId = new PostulacionEstudianteId(id, idEstudiante, idOfertaEntSs);
        return ResponseEntity.ok(service.findById(compositeId));
    }

    @GetMapping("/estudiante/{estudianteId}")
    public ResponseEntity<List<PostulacionEstudiante>> findByEstudiante(@PathVariable UUID estudianteId) {
        return ResponseEntity.ok(service.findByEstudianteId(estudianteId));
    }

    @GetMapping("/oferta/{ofertaId}")
    public ResponseEntity<List<PostulacionEstudiante>> findByOfertaEntidad(@PathVariable UUID ofertaId) {
        return ResponseEntity.ok(service.findByOfertaEntidadId(ofertaId));
    }

    @PostMapping
    public ResponseEntity<PostulacionEstudiante> create(@RequestBody PostulacionEstudiante entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}/{idEstudiante}/{idOfertaEntSs}")
    public ResponseEntity<PostulacionEstudiante> update(
            @PathVariable UUID id,
            @PathVariable UUID idEstudiante,
            @PathVariable UUID idOfertaEntSs,
            @RequestBody PostulacionEstudiante entity) {
        PostulacionEstudianteId compositeId = new PostulacionEstudianteId(id, idEstudiante, idOfertaEntSs);
        return ResponseEntity.ok(service.update(compositeId, entity));
    }

    @DeleteMapping("/{id}/{idEstudiante}/{idOfertaEntSs}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @PathVariable UUID idEstudiante,
            @PathVariable UUID idOfertaEntSs) {
        PostulacionEstudianteId compositeId = new PostulacionEstudianteId(id, idEstudiante, idOfertaEntSs);
        service.delete(compositeId);
        return ResponseEntity.noContent().build();
    }
}
