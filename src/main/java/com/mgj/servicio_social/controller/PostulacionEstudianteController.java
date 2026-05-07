package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.postulacionDTO.PostulacionRequestDTO;
import com.mgj.servicio_social.dto.postulacionDTO.PostulacionResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.PostulacionEstudianteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/postulaciones")
@RequiredArgsConstructor
@Tag(name = "Postulaciones", description = "Procesos de aplicación de los estudiantes a las ofertas de las entidades")
public class PostulacionEstudianteController {

    private final PostulacionEstudianteService service;

    @Operation(summary = "Detalles de postulación asignada", description = "Verifica el estado (ACEPTADO, PENDIENTE, RECHAZADO) de una aplicación específica.")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "Identificador central") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Historial de postulaciones por estudiante", description = "Rastrea todas las ofertas a las que un estudiante particular ha optado.")
    @GetMapping("/estudiante/{estudianteId}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findByEstudiante(
            @Parameter(description = "UUID del usuario/estudiante") @PathVariable UUID estudianteId) {
        List<PostulacionResponseDTO> postulaciones = service.findByEstudianteId(estudianteId);
        return ResponseEntity.ok(GenericListData.<PostulacionResponseDTO>builder().data(postulaciones).build());
    }

    @Operation(summary = "Postulantes en una oferta", description = "Genera el listado de candidatos que han aplicado a una vacante concreta.")
    @GetMapping("/oferta/{ofertaId}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> findByOfertaEntidad(
            @Parameter(description = "UUID base de la oferta de la entidad") @PathVariable UUID ofertaId) {
        List<PostulacionResponseDTO> postulaciones = service.findByOfertaEntidadId(ofertaId);
        return ResponseEntity.ok(GenericListData.<PostulacionResponseDTO>builder().data(postulaciones).build());
    }

    @Operation(summary = "Aplicar a oferta (Postularse)", description = "El estudiante somete su candidatura formalmente para acceder a una plaza o cupo disponible.")
    @PostMapping
    @PreAuthorize("hasRole('Estudiante')")
    public ResponseEntity<ModeloGenerico> create(@RequestBody PostulacionRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Aceptar postulación", description = "Marca la postulación como aceptada y elimina las demás del mismo estudiante.")
    @PatchMapping("/{id}/aceptar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> aceptarPostulacion(@PathVariable UUID id) {
        return ResponseEntity.ok(service.aceptarPostulacion(id));
    }

    @Operation(summary = "Rechazar postulación", description = "Marca la postulación como rechazada.")
    @PatchMapping("/{id}/rechazar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> rechazarPostulacion(@PathVariable UUID id) {
        return ResponseEntity.ok(service.rechazarPostulacion(id));
    }
}
