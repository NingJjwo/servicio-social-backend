package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.event.AsistenciaInjustificadaEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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
        UUID entidadId = resolveEntidadSsId();

        return postulacionRepository.findByOfertaEntidad_Entidad_IdAndEstadoTrueAndRechazadoFalse(entidadId).stream()
                .map(p -> {
                    ActividadEstudiante ae = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(idActividad, p.getEstudiante().getId())
                            .orElse(null);
                    return StudentAttendanceResponse.from(p, ae);
                })
                .toList();
    }

    @Transactional
    public void registerMassiveAttendance(AsistenciaBulkRequest request) {
        Actividad actividad = actividadRepository.findById(request.idActividad())
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        validateSchedule(actividad);

        for (UUID estudianteId : request.idEstudiantes()) {
            ActividadEstudiante ae = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(request.idActividad(), estudianteId)
                    .orElseGet(() -> newActividadEstudiante(actividad, estudianteId));

            ae.setAsistencia(request.asistencia());
            actividadEstudianteRepository.save(ae);

            if (Boolean.FALSE.equals(request.asistencia())) {
                eventPublisher.publishEvent(new AsistenciaInjustificadaEvent(this, estudianteId, request.idActividad()));
            }
        }
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Asistencia masiva registrada: actividad=" + request.idActividad()
                        + ", estudiantes=" + request.idEstudiantes().size()
                        + ", asistencia=" + request.asistencia());
    }

    @Transactional
    public void validarActividad(UUID idActividadEstudiante) {
        ActividadEstudiante ae = actividadEstudianteRepository.findById(idActividadEstudiante)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado"));

        if (!Boolean.TRUE.equals(ae.getAsistencia())) {
            return;
        }

        ae.setHorasValidadas(ae.getActividad().getValorHoras());
        actividadEstudianteRepository.save(ae);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Actividad validada id=" + idActividadEstudiante
                        + ", horas=" + ae.getActividad().getValorHoras());
    }

    private UUID resolveEntidadSsId() {
        UUID usuarioId = SecurityUtils.getCurrentUserId();
        if (usuarioId == null) {
            throw new BadRequestException("Token inválido: falta claim ss-id");
        }
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
        if (usuario.getEntidadSs() == null) {
            throw new BadRequestException("El usuario no pertenece a una entidad receptora");
        }
        return usuario.getEntidadSs().getId();
    }

    private ActividadEstudiante newActividadEstudiante(Actividad actividad, UUID estudianteId) {
        return ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(usuarioRepository.getReferenceById(estudianteId))
                .build();
    }

    private void validateSchedule(Actividad actividad) {
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(actividad.getHoraInicio()) || now.isAfter(actividad.getHoraFin())) {
            throw new BadRequestException("No se puede registrar asistencia fuera del rango horario de la actividad");
        }
    }
}
