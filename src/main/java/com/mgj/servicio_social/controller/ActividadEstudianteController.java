package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ActividadEstudianteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import com.mgj.servicio_social.service.IFileStorageService;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/actividades-estudiantes")
@RequiredArgsConstructor
@Tag(name = "Actividades de Estudiantes", description = "Control de asistencia y seguimiento de la ejecución de actividades por estudiante")
public class ActividadEstudianteController {

    private final ActividadEstudianteService service;
    private final IFileStorageService fileStorageService;

    @Value("${app.actividades-folder}")
    private String actividadesFolder;

    @Operation(summary = "Consultar historial general", description = "Devuelve ltodos los registros disponibles de actividades realizadas por los estudiantes.")
    @GetMapping
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findAll() {
        List<ActividadEstudianteResponseDTO> list = service.findAll();
        return ResponseEntity.ok(GenericListData.<ActividadEstudianteResponseDTO>builder().data(list).build());
    }

    @Operation(summary = "Obtener seguimiento específico", description = "Recupera la calificación, asistencia y evidencias exactas de un cruce entre actividad y estudiante.")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Listar asistentes de una actividad", description = "Filtra todos los registros asociados exclusivamente a una actividad puntual.")
    @GetMapping("/actividad/{actividadId}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findByActividad(
            @Parameter(description = "UUID de la actividad base") @PathVariable UUID actividadId) {
        List<ActividadEstudianteResponseDTO> list = service.findByActividadId(actividadId);
        return ResponseEntity.ok(GenericListData.<ActividadEstudianteResponseDTO>builder().data(list).build());
    }

    @Operation(summary = "Historial por estudiante", description = "Obtiene todo el conjunto de tareas y asistencias correspondientes a un único estudiante.")
    @GetMapping("/estudiante/{estudianteId}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findByEstudiante(
            @Parameter(description = "UUID del usuario/estudiante") @PathVariable UUID estudianteId) {
        List<ActividadEstudianteResponseDTO> list = service.findByEstudianteId(estudianteId);
        return ResponseEntity.ok(GenericListData.<ActividadEstudianteResponseDTO>builder().data(list).build());
    }

    @Operation(summary = "Registrar control de actividad", description = "Toma nota de asistencia o califica a un estudiante sobre una actividad en ejecución.")
    @PostMapping(consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> create(@ModelAttribute ActividadEstudianteRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Calificar actividad", description = "Registra la calificación, observación y retroalimentación del tutor, marcando la asistencia como confirmada.")
    @PutMapping("/{id}/calificar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> calificar(
            @Parameter(description = "ID del registro") @PathVariable UUID id,
            @RequestBody CalificarRequestDTO dto) {
        return ResponseEntity.ok(service.calificar(id, dto.calificacion(), dto.observacion(), dto.retroalimentacionEnt()));
    }

    @Operation(summary = "Eliminar seguimiento", description = "Borra el registro de la participación de un estudiante frente a una actividad.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> delete(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Registro eliminado exitosamente").build());
    }

    public record CalificarRequestDTO(
            BigDecimal calificacion,
            String observacion,
            String retroalimentacionEnt
    ) {}

    @Operation(summary = "Ver archivo de evidencia de la actividad", description = "Permite visualizar o descargar el archivo de evidencia adjunto por el estudiante.")
    @GetMapping("/archivo/{fileName:.+}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<Resource> verArchivo(@PathVariable String fileName) {
        Resource resource = fileStorageService.loadFileAsResource(actividadesFolder, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
