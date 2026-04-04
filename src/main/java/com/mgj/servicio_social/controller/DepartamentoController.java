package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.service.DepartamentoService;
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
@RequestMapping("/api/departamentos")
@RequiredArgsConstructor
@Tag(name = "Ubicación Geográfica: Departamentos", description = "Catálogo de los departamentos territoriales disponibles para las entidades")
public class DepartamentoController {

    private final DepartamentoService service;

    @Operation(summary = "Listar todos los departamentos", description = "Regresa la lista completa de departamentos a nivel nacional registrados en sistema.")
    @GetMapping
    public ResponseEntity<List<Departamento>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

}
