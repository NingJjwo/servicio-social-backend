package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.event.AsistenciaInjustificadaEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AsistenciaService {

    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final ActividadRepository actividadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public List<StudentAttendanceResponse> getAssignedStudents(UUID idActividad) {
        Actividad actividad = actividadRepository.findById(idActividad)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        UUID entidadId = resolveEntidadSsId();
        if (!actividad.getOfertaEntidad().getEntidad().getId().equals(entidadId)) {
            throw new AccessDeniedException("No tiene acceso a los estudiantes de esta actividad");
        }

        List<ActividadEstudiante> actividadEstudiantes = actividadEstudianteRepository.findByActividad_Id(idActividad);
        Map<UUID, ActividadEstudiante> actividadEstudianteMap = actividadEstudiantes.stream()
                .collect(Collectors.toMap(registro -> registro.getEstudiante().getId(), registro -> registro));

        return postulacionesAceptadasEnOferta(actividad).stream()
                .map(postulacion -> {
                    ActividadEstudiante registro = actividadEstudianteMap.get(postulacion.getEstudiante().getId());
                    return StudentAttendanceResponse.from(postulacion, registro);
                })
                .toList();
    }

    @Transactional
    public void registerMassiveAttendance(AsistenciaBulkRequest request) {
        Actividad actividad = actividadRepository.findById(request.idActividad())
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        validateSchedule(actividad);

        Set<UUID> estudiantesAsignados = estudiantesAceptadosEnOferta(actividad);

        List<ActividadEstudiante> registros = request.idEstudiantes().stream()
                .map(estudianteId -> registrarAsistenciaEstudiante(actividad, estudianteId, request.asistencia(), estudiantesAsignados))
                .toList();

        actividadEstudianteRepository.saveAll(registros);

        publishAbsenceEvents(registros);

        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Asistencia masiva registrada: actividad=" + request.idActividad()
                        + ", estudiantes=" + request.idEstudiantes().size()
                        + ", asistencia=" + request.asistencia());
    }

    @Transactional
    public void validarActividad(UUID idActividadEstudiante) {
        ActividadEstudiante registro = actividadEstudianteRepository.findById(idActividadEstudiante)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado"));

        if (!registro.validarHoras()) {
            throw new BadRequestException("No se pudieron validar las horas de la actividad");
        }

        actividadEstudianteRepository.save(registro);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Actividad validada id=" + idActividadEstudiante
                        + ", horas=" + registro.getActividad().getValorHoras());
    }

    private ActividadEstudiante registrarAsistenciaEstudiante(Actividad actividad, UUID estudianteId,
                                                             Boolean asistencia, Set<UUID> estudiantesAsignados) {
        Usuario estudiante = usuarioRepository.findById(estudianteId)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + estudianteId));
        if (!estudiantesAsignados.contains(estudianteId)) {
            throw new BadRequestException("El estudiante no tiene una postulación aceptada en la oferta de la actividad: " + estudianteId);
        }

        ActividadEstudiante registro = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(actividad.getId(), estudianteId)
                .orElseGet(() -> newActividadEstudiante(actividad, estudiante));
        registro.registrarAsistencia(asistencia);
        return registro;
    }

    private Set<UUID> estudiantesAceptadosEnOferta(Actividad actividad) {
        return postulacionesAceptadasEnOferta(actividad).stream()
                .map(postulacion -> postulacion.getEstudiante().getId())
                .collect(Collectors.toSet());
    }

    private List<PostulacionEstudiante> postulacionesAceptadasEnOferta(Actividad actividad) {
        return postulacionRepository.findByOfertaEntidadId(actividad.getOfertaEntidad().getId()).stream()
                .filter(PostulacionEstudiante::esAceptada)
                .toList();
    }

    private void publishAbsenceEvents(List<ActividadEstudiante> registros) {
        registros.stream()
                .filter(ActividadEstudiante::esAusencia)
                .forEach(registro ->
                        eventPublisher.publishEvent(new AsistenciaInjustificadaEvent(
                                this, registro.getEstudiante().getId(), registro.getActividad().getId())));
    }

    private UUID resolveEntidadSsId() {
        UUID usuarioId = Optional.ofNullable(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new BadRequestException("Token inválido: falta claim ss-id"));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
        return usuario.idEntidadSs()
                .orElseThrow(() -> new BadRequestException("El usuario no pertenece a una entidad receptora"));
    }

    private ActividadEstudiante newActividadEstudiante(Actividad actividad, Usuario estudiante) {
        return ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(estudiante)
                .build();
    }

    private void validateSchedule(Actividad actividad) {
        if (!actividad.estaDentroDelHorario(LocalDateTime.now())) {
            throw new BadRequestException("No se puede registrar asistencia fuera del rango horario de la actividad");
        }
    }
}