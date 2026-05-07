package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.service.MunicipioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/municipios")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Ubicación Geográfica: Municipios", description = "Base de datos y catálogo de todos los municipios configurados para ubicar entidades")
public class MunicipioController {

    private final MunicipioService service;

    @Operation(summary = "Ver catálogo de municipios por departamento", description = "Retorna el listado de municipios pertenecientes a un departamento específico.")
    @GetMapping("/departamento/{departamentoId}")
    public ResponseEntity<ModeloGenerico> findByDepartamento(
            @Parameter(description = "Identificador único asignado al departamento") @PathVariable UUID departamentoId) {
        List<Municipio> municipios = service.findByDepartamentoId(departamentoId);
        return ResponseEntity.ok(GenericListData.<Municipio>builder().data(municipios).build());
    }
}
