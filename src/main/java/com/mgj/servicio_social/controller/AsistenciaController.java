package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.AsistenciaService;
import com.mgj.servicio_social.exception.BadRequestException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/asistencia")
@RequiredArgsConstructor
@Tag(name = "Asistencia", description = "Gestión de asistencia diaria y validación de horas")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;
    private final UsuarioRepository usuarioRepository;

    @Operation(summary = "Listar estudiantes asignados", description = "Obtiene los estudiantes aceptados en la entidad del usuario actual.")
    @GetMapping("/estudiantes/{idActividad}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> getEstudiantes(JwtAuthenticationToken token, @PathVariable UUID idActividad) {
        UUID entidadId = getEntidadSsId(token);
        List<StudentAttendanceResponse> estudiantes = asistenciaService.getAssignedStudents(entidadId, idActividad);
        return ResponseEntity.ok(GenericListData.<StudentAttendanceResponse>builder().data(estudiantes).build());
    }

    @Operation(summary = "Registro masivo de asistencia", description = "Marca presente o ausente a un grupo de estudiantes para una actividad.")
    @PostMapping("/registrar")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> registrarAsistencia(@RequestBody AsistenciaBulkRequest request) {
        asistenciaService.registerMassiveAttendance(request);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Asistencia registrada exitosamente").build());
    }

    @Operation(summary = "Validar actividad individual", description = "Aprueba las horas de una actividad para un estudiante específico.")
    @PostMapping("/validar/{idActividadEstudiante}")
    @PreAuthorize("hasAnyRole('Entidad', 'Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> validarActividad(@PathVariable UUID idActividadEstudiante) {
        asistenciaService.validarActividad(idActividadEstudiante);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Actividad validada y horas sumadas").build());
    }

    private UUID getEntidadSsId(JwtAuthenticationToken token) {
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        if (idUsuarioStr == null) throw new BadRequestException("Token inválido: falta claim ss-id");
        
        Usuario usuario = usuarioRepository.findById(UUID.fromString(idUsuarioStr.toString()))
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
        
        if (usuario.getEntidadSs() == null) throw new BadRequestException("El usuario no pertenece a una entidad receptora");
        
        return usuario.getEntidadSs().getId();
    }
}
