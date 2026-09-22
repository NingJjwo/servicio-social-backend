package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@PreAuthorize("permitAll()")
@Tag(name = "Health", description = "Salud del sistema")
public class HealthController {

    @GetMapping
    @Operation(summary = "Verificar estado del servidor", description = "Retorna 200 OK si el backend está activo.")
    public ResponseEntity<ModeloGenerico> healthCheck() {
        return ResponseEntity.ok(GenericResponse.builder().mensaje("UP").build());
    }
}