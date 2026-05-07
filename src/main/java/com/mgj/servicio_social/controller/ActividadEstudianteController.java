package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ActividadEstudianteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/actividades-estudiantes")
@RequiredArgsConstructor
@Tag(name = "Actividades de Estudiantes", description = "Control de asistencia y seguimiento de la ejecución de actividades por estudiante")
public class ActividadEstudianteController {

    private final ActividadEstudianteService service;

    @Operation(summary = "Consultar historial general", description = "Devuelve ltodos los registros disponibles de actividades realizadas por los estudiantes.")
    @GetMapping
    public ResponseEntity<List<ActividadEstudianteResponseDTO>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Obtener seguimiento específico", description = "Recupera la calificación, asistencia y evidencias exactas de un cruce entre actividad y estudiante.")
    @GetMapping("/{id}")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Listar asistentes de una actividad", description = "Filtra todos los registros asociados exclusivamente a una actividad puntual.")
    @GetMapping("/actividad/{actividadId}")
    public ResponseEntity<List<ActividadEstudianteResponseDTO>> findByActividad(
            @Parameter(description = "UUID de la actividad base") @PathVariable UUID actividadId) {
        return ResponseEntity.ok(service.findByActividadId(actividadId));
    }

    @Operation(summary = "Historial por estudiante", description = "Obtiene todo el conjunto de tareas y asistencias correspondientes a un único estudiante.")
    @GetMapping("/estudiante/{estudianteId}")
    public ResponseEntity<List<ActividadEstudianteResponseDTO>> findByEstudiante(
            @Parameter(description = "UUID del usuario/estudiante") @PathVariable UUID estudianteId) {
        return ResponseEntity.ok(service.findByEstudianteId(estudianteId));
    }

    @Operation(summary = "Registrar control de actividad", description = "Toma nota de asistencia o califica a un estudiante sobre una actividad en ejecución.")
    @PostMapping(consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ModeloGenerico> create(@ModelAttribute ActividadEstudianteRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Calificar actividad", description = "Registra la calificación, observación y retroalimentación del tutor, marcando la asistencia como confirmada.")
    @PutMapping("/{id}/calificar")
    public ResponseEntity<ModeloGenerico> calificar(
            @Parameter(description = "ID del registro") @PathVariable UUID id,
            @RequestBody CalificarRequestDTO dto) {
        return ResponseEntity.ok(service.calificar(id, dto.calificacion(), dto.observacion(), dto.retroalimentacionEnt()));
    }

    @Operation(summary = "Eliminar seguimiento", description = "Borra el registro de la participación de un estudiante frente a una actividad.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    public record CalificarRequestDTO(
            BigDecimal calificacion,
            String observacion,
            String retroalimentacionEnt
    ) {}
}
