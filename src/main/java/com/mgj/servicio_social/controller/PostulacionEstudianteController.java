package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.postulacionDTO.PostulacionRequestDTO;
import com.mgj.servicio_social.dto.postulacionDTO.PostulacionResponseDTO;
import com.mgj.servicio_social.service.PostulacionEstudianteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/postulaciones")
@RequiredArgsConstructor
@Tag(name = "Postulaciones", description = "Procesos de aplicación de los estudiantes a las ofertas de las entidades")
public class PostulacionEstudianteController {

    private final PostulacionEstudianteService service;

    @Operation(summary = "Lista general de postulaciones", description = "Devuelve todo el registro histórico y actual de postulaciones de los estudiantes a distintas plazas.")
    @GetMapping
    public ResponseEntity<List<PostulacionResponseDTO>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Detalles de postulación asignada", description = "Verifica el estado (ACEPTADO, PENDIENTE, RECHAZADO) de una aplicación específica.")
    @GetMapping("/{id}")
    public ResponseEntity<PostulacionResponseDTO> findById(
            @Parameter(description = "Identificador central") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Historial de postulaciones por estudiante", description = "Rastrea todas las ofertas a las que un estudiante particular ha optado.")
    @GetMapping("/estudiante/{estudianteId}")
    public ResponseEntity<List<PostulacionResponseDTO>> findByEstudiante(
            @Parameter(description = "UUID del usuario/estudiante") @PathVariable UUID estudianteId) {
        return ResponseEntity.ok(service.findByEstudianteId(estudianteId));
    }

    @Operation(summary = "Postulantes en una oferta", description = "Genera el listado de candidatos que han aplicado a una vacante concreta.")
    @GetMapping("/oferta/{ofertaId}")
    public ResponseEntity<List<PostulacionResponseDTO>> findByOfertaEntidad(
            @Parameter(description = "UUID base de la oferta de la entidad") @PathVariable UUID ofertaId) {
        return ResponseEntity.ok(service.findByOfertaEntidadId(ofertaId));
    }

    @Operation(summary = "Aplicar a oferta (Postularse)", description = "El estudiante somete su candidatura formalmente para acceder a una plaza o cupo disponible.")
    @PostMapping
    public ResponseEntity<PostulacionResponseDTO> create(@RequestBody PostulacionRequestDTO dto) {
        return new ResponseEntity<>(service.save(dto), HttpStatus.CREATED);
    }

    @Operation(summary = "Avalar o rechazar postulación", description = "Permite a la entidad o administración decidir sobre la aceptación (ajustar estado boolean) del estudiante.")
    @PutMapping("/{id}")
    public ResponseEntity<PostulacionResponseDTO> update(
            @Parameter(description = "Identificador central") @PathVariable UUID id,
            @RequestBody PostulacionRequestDTO dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    @Operation(summary = "Anular aplicación", description = "El estudiante o administrador cancela drásticamente la postulación de la base de datos.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identificador central") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
