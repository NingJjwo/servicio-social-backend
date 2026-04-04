package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.service.MunicipioService;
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
@RequestMapping("/api/municipios")
@RequiredArgsConstructor
@Tag(name = "Ubicación Geográfica: Municipios", description = "Base de datos y catálogo de todos los municipios configurados para ubicar entidades")
public class MunicipioController {

    private final MunicipioService service;

    @Operation(summary = "Ver catálogo de municipios", description = "Retorna de manera exhaustiva todo el listado de municipios cargado en el sistema.")
    @GetMapping("/departamento/{departamentoId}")
    public ResponseEntity<List<Municipio>> findByDepartamento(
            @Parameter(description = "Identificador único asignado al departamento") @PathVariable UUID departamentoId) {
        return ResponseEntity.ok(service.findByDepartamentoId(departamentoId));
    }

}
