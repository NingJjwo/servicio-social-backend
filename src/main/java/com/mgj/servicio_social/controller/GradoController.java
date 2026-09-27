package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.usuarioDTO.GradoRequestDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.CurrentUserService;
import com.mgj.servicio_social.service.GradoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/grados")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
@Tag(name = "Grados", description = "Gestión dinámica de los grados académicos de la institución")
public class GradoController {

    private final GradoService gradoService;
    private final CurrentUserService currentUserService;

    @Operation(summary = "Listar grados de la institución", description = "Obtiene los grados configurados para la institución del coordinador actual.")
    @GetMapping
    public ResponseEntity<ModeloGenerico> findAll(JwtAuthenticationToken token) {
        return ResponseEntity.ok(GenericListData.<Grado>builder()
                .data(gradoService.findByEntidadEdu(currentUserService.getEntidadEducativaId(token)))
                .build());
    }

    @Operation(summary = "Registrar nuevo grado", description = "Crea un grado (ej: 10-A, 11-B) para la institución.")
    @PostMapping
    public ResponseEntity<ModeloGenerico> create(JwtAuthenticationToken token,
            @Valid @RequestBody GradoRequestDTO request) {
        return new ResponseEntity<>(
                gradoService.save(request.nombre(), currentUserService.getEntidadEducativaId(token)),
                HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar grado", description = "Modifica el nombre de un grado existente.")
    @PutMapping("/{id}")
    public ResponseEntity<ModeloGenerico> update(JwtAuthenticationToken token, @PathVariable UUID id,
            @Valid @RequestBody GradoRequestDTO request) {
        return ResponseEntity.ok(gradoService.update(id, request.nombre(), token));
    }

    @Operation(summary = "Eliminar grado", description = "Elimina un grado del registro.")
    @DeleteMapping("/{id}")
    public ResponseEntity<ModeloGenerico> delete(JwtAuthenticationToken token, @PathVariable UUID id) {
        gradoService.delete(id, token);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Grado eliminado exitosamente").build());
    }
}