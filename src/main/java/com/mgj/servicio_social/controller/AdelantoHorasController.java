package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.adelanto.AdelantoHorasRequestDTO;
import com.mgj.servicio_social.dto.adelanto.AdelantoHorasResponseDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.AdelantoHorasService;
import com.mgj.servicio_social.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
    public ResponseEntity<ModeloGenerico> registrar(@Valid @RequestBody AdelantoHorasRequestDTO dto) {
        UUID coordinadorId = SecurityUtils.getCurrentUserId();
        if (coordinadorId == null) {
            throw new BadRequestException("No se pudo identificar al coordinador desde el token");
        }
        AdelantoHorasResponseDTO response = adelantoHorasService.registrarAdelanto(dto, coordinadorId);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Adelanto de horas registrado exitosamente").build());
    }

    @Operation(summary = "Listar adelantos por estudiante", description = "Obtiene todos los registros de adelanto de horas de un estudiante especifico.")
    @GetMapping("/estudiante/{estudianteId}")
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public ResponseEntity<ModeloGenerico> listarPorEstudiante(@PathVariable UUID estudianteId) {
        List<AdelantoHorasResponseDTO> lista = adelantoHorasService.listarAdelantosPorEstudiante(estudianteId);
        return ResponseEntity.ok(GenericListData.<AdelantoHorasResponseDTO>builder().data(lista).build());
    }

    @Operation(summary = "Listar todos los adelantos", description = "Obtiene todos los registros de adelanto de horas registrados en el sistema.")
    @GetMapping
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public ResponseEntity<ModeloGenerico> listarTodas() {
        List<AdelantoHorasResponseDTO> lista = adelantoHorasService.listarTodas();
        return ResponseEntity.ok(GenericListData.<AdelantoHorasResponseDTO>builder().data(lista).build());
    }

    @Operation(summary = "Eliminar adelanto de horas", description = "Elimina un registro de adelanto de horas por su identificador.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Coordinador','Admin')")
    public ResponseEntity<ModeloGenerico> eliminar(@PathVariable UUID id) {
        adelantoHorasService.eliminarAdelanto(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Adelanto de horas eliminado exitosamente").build());
    }
}
