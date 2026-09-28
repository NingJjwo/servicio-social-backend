package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.AsistenciaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/asistencia")
@RequiredArgsConstructor
@Tag(name = "Asistencia", description = "Gestión de asistencia diaria y validación de horas")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;

    @Operation(summary = "Listar estudiantes asignados", description = "Obtiene los estudiantes aceptados en la oferta de la actividad indicada.")
    @GetMapping("/estudiantes/{idActividad}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public GenericListData<StudentAttendanceResponse> getEstudiantes(@PathVariable UUID idActividad) {
        return GenericListData.<StudentAttendanceResponse>builder().data(asistenciaService.getAssignedStudents(idActividad)).build();
    }

    @Operation(summary = "Registro masivo de asistencia", description = "Marca presente o ausente a un grupo de estudiantes para una actividad.")
    @PostMapping("/registrar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public GenericResponse registrarAsistencia(@Valid @RequestBody AsistenciaBulkRequest request) {
        asistenciaService.registerMassiveAttendance(request);
        return GenericResponse.builder().mensaje("Asistencia registrada exitosamente").build();
    }

    @Operation(summary = "Validar actividad individual", description = "Aprueba las horas de una actividad para un estudiante específico.")
    @PostMapping("/validar/{idActividadEstudiante}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public GenericResponse validarActividad(@PathVariable UUID idActividadEstudiante) {
        asistenciaService.validarActividad(idActividadEstudiante);
        return GenericResponse.builder().mensaje("Actividad validada y horas sumadas").build();
    }
}