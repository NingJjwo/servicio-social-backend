package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.CurrentUserService;
import com.mgj.servicio_social.service.GradoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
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
        log.info("[GradoController] findAll called");
        return ResponseEntity.ok(GenericListData.<Grado>builder()
                .data(gradoService.findByEntidadEdu(currentUserService.getEntidadEducativaId(token)))
                .build());
    }

    @Operation(summary = "Registrar nuevo grado", description = "Crea un grado (ej: 10-A, 11-B) para la institución.")
    @PostMapping
    public ResponseEntity<ModeloGenerico> create(JwtAuthenticationToken token, @RequestBody Grado grado) {
        return new ResponseEntity<>(gradoService.save(grado, currentUserService.getEntidadEducativaId(token)), HttpStatus.CREATED);
    }

    @Operation(summary = "Actualizar grado", description = "Modifica el nombre de un grado existente.")
    @PutMapping("/{id}")
    public ResponseEntity<ModeloGenerico> update(@PathVariable UUID id, @RequestBody Grado grado) {
        return ResponseEntity.ok(gradoService.update(id, grado));
    }

    @Operation(summary = "Eliminar grado", description = "Elimina un grado del registro.")
    @DeleteMapping("/{id}")
    public ResponseEntity<ModeloGenerico> delete(@PathVariable UUID id) {
        gradoService.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Grado eliminado exitosamente").build());
    }
}
