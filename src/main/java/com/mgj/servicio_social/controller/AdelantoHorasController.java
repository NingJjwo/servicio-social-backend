package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.adelanto.AdelantoHorasRequestDTO;
import com.mgj.servicio_social.dto.adelanto.AdelantoHorasResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.AdelantoHorasService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/adelanto-horas")
@RequiredArgsConstructor
@Tag(name = "Adelanto de Horas", description = "Gestion de adelanto de horas de servicio social")
public class AdelantoHorasController {

    private final AdelantoHorasService adelantoHorasService;

    @Operation(summary = "Registrar adelanto de horas", description = "Registra horas adelantadas de actividades internas para un estudiante.")
    @PostMapping("/registrar")
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public ResponseEntity<GenericResponse> registrar(@Valid @RequestBody AdelantoHorasRequestDTO dto) {
        adelantoHorasService.registrarAdelanto(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GenericResponse.builder().mensaje("Adelanto de horas registrado exitosamente").build());
    }

    @Operation(summary = "Listar adelantos por estudiante", description = "Obtiene todos los registros de adelanto de horas de un estudiante especifico.")
    @GetMapping("/estudiante/{estudianteId}")
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public GenericListData<AdelantoHorasResponseDTO> listarPorEstudiante(@PathVariable UUID estudianteId) {
        return GenericListData.<AdelantoHorasResponseDTO>builder().data(adelantoHorasService.listarAdelantosPorEstudiante(estudianteId)).build();
    }

    @Operation(summary = "Listar todos los adelantos", description = "Obtiene todos los registros de adelanto de horas registrados en el sistema.")
    @GetMapping
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public GenericListData<AdelantoHorasResponseDTO> listarTodas() {
        return GenericListData.<AdelantoHorasResponseDTO>builder().data(adelantoHorasService.listarTodas()).build();
    }

    @Operation(summary = "Eliminar adelanto de horas", description = "Elimina un registro de adelanto de horas por su identificador.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public GenericResponse eliminar(@PathVariable UUID id) {
        adelantoHorasService.eliminarAdelanto(id);
        return GenericResponse.builder().mensaje("Adelanto de horas eliminado exitosamente").build();
    }
}