package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.dto.ActividadDTO.CalificarRequestDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.ActividadEstudianteService;
import com.mgj.servicio_social.service.IFileStorageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    @Operation(summary = "Consultar historial general", description = "Devuelve todos los registros disponibles de actividades realizadas por los estudiantes.")
    @GetMapping
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public GenericListData<ActividadEstudianteResponseDTO> findAll() {
        return GenericListData.<ActividadEstudianteResponseDTO>builder().data(service.findAll()).build();
    }

    @Operation(summary = "Obtener seguimiento específico", description = "Recupera la calificación, asistencia y evidencias exactas de un cruce entre actividad y estudiante.")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ActividadEstudianteResponseDTO findById(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        return service.findById(id);
    }

    @Operation(summary = "Listar asistentes de una actividad", description = "Filtra todos los registros asociados exclusivamente a una actividad puntual.")
    @GetMapping("/actividad/{actividadId}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public GenericListData<ActividadEstudianteResponseDTO> findByActividad(
            @Parameter(description = "UUID de la actividad base") @PathVariable UUID actividadId) {
        return GenericListData.<ActividadEstudianteResponseDTO>builder().data(service.findByActividadId(actividadId)).build();
    }

    @Operation(summary = "Historial por estudiante", description = "Obtiene todo el conjunto de tareas y asistencias correspondientes a un único estudiante.")
    @GetMapping("/estudiante/{estudianteId}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Coordinador', 'Admin')")
    public GenericListData<ActividadEstudianteResponseDTO> findByEstudiante(
            @Parameter(description = "UUID del usuario/estudiante") @PathVariable UUID estudianteId) {
        return GenericListData.<ActividadEstudianteResponseDTO>builder().data(service.findByEstudianteId(estudianteId)).build();
    }

    @Operation(summary = "Registrar control de actividad", description = "Toma nota de asistencia o califica a un estudiante sobre una actividad en ejecución.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ActividadEstudianteResponseDTO> create(@Valid @ModelAttribute ActividadEstudianteRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Calificar actividad", description = "Registra la calificación, observación y retroalimentación del tutor, marcando la asistencia como confirmada.")
    @PutMapping("/{id}/calificar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ActividadEstudianteResponseDTO calificar(
            @Parameter(description = "ID del registro") @PathVariable UUID id,
            @Valid @RequestBody CalificarRequestDTO dto) {
        return service.calificar(id, dto.calificacion(), dto.observacion(), dto.retroalimentacionEnt());
    }

    @Operation(summary = "Eliminar seguimiento", description = "Borra el registro de la participación de un estudiante frente a una actividad.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public GenericResponse delete(
            @Parameter(description = "ID del registro") @PathVariable UUID id) {
        service.delete(id);
        return GenericResponse.builder().mensaje("Registro eliminado exitosamente").build();
    }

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
