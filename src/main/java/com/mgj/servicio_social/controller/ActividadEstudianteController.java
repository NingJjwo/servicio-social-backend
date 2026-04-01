package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.ActividadEstudianteId;
import com.mgj.servicio_social.service.ActividadEstudianteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/actividades-estudiantes")
@RequiredArgsConstructor
public class ActividadEstudianteController {

    private final ActividadEstudianteService service;

    @GetMapping
    public ResponseEntity<List<ActividadEstudiante>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}/{idActividad}/{idEstudiante}")
    public ResponseEntity<ActividadEstudiante> findById(
            @PathVariable UUID id,
            @PathVariable UUID idActividad,
            @PathVariable UUID idEstudiante) {
        ActividadEstudianteId compositeId = new ActividadEstudianteId(id, idActividad, idEstudiante);
        return ResponseEntity.ok(service.findById(compositeId));
    }

    @GetMapping("/actividad/{actividadId}")
    public ResponseEntity<List<ActividadEstudiante>> findByActividad(@PathVariable UUID actividadId) {
        return ResponseEntity.ok(service.findByActividadId(actividadId));
    }

    @GetMapping("/estudiante/{estudianteId}")
    public ResponseEntity<List<ActividadEstudiante>> findByEstudiante(@PathVariable UUID estudianteId) {
        return ResponseEntity.ok(service.findByEstudianteId(estudianteId));
    }

    @PostMapping
    public ResponseEntity<ActividadEstudiante> create(@RequestBody ActividadEstudiante entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @PutMapping("/{id}/{idActividad}/{idEstudiante}")
    public ResponseEntity<ActividadEstudiante> update(
            @PathVariable UUID id,
            @PathVariable UUID idActividad,
            @PathVariable UUID idEstudiante,
            @RequestBody ActividadEstudiante entity) {
        ActividadEstudianteId compositeId = new ActividadEstudianteId(id, idActividad, idEstudiante);
        return ResponseEntity.ok(service.update(compositeId, entity));
    }

    @DeleteMapping("/{id}/{idActividad}/{idEstudiante}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @PathVariable UUID idActividad,
            @PathVariable UUID idEstudiante) {
        ActividadEstudianteId compositeId = new ActividadEstudianteId(id, idActividad, idEstudiante);
        service.delete(compositeId);
        return ResponseEntity.noContent().build();
    }
}
