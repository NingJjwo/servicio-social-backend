package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.DepartamentoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/departamentos")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Ubicación Geográfica: Departamentos", description = "Catálogo de los departamentos territoriales disponibles para las entidades")
public class DepartamentoController {

    private final DepartamentoService service;

    @Operation(summary = "Listar todos los departamentos", description = "Regresa la lista completa de departamentos a nivel nacional registrados en sistema.")
    @GetMapping
    public ResponseEntity<ModeloGenerico> findAll() {
        return ResponseEntity.ok(GenericListData.<Departamento>builder().data(service.findAll()).build());
    }
}