package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.event.AsistenciaInjustificadaEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AsistenciaService {

    private final PostulacionEstudianteRepository postulacionRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final ActividadRepository actividadRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<StudentAttendanceResponse> getAssignedStudents(UUID entidadId, UUID idActividad) {
        List<PostulacionEstudiante> postulaciones = postulacionRepository.findByOfertaEntidad_Entidad_IdAndEstadoTrueAndRechazadoFalse(entidadId);
        
        return postulaciones.stream().map(p -> {
            ActividadEstudiante ae = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(idActividad, p.getEstudiante().getId())
                .orElse(null);
            
            return new StudentAttendanceResponse(
                p.getEstudiante().getId(),
                p.getEstudiante().getNombres(),
                p.getEstudiante().getApellidos(),
                p.getEstudiante().getIdentificacion(),
                ae != null ? ae.getAsistencia() : false,
                ae != null ? "REGISTRADA" : "PENDIENTE"
            );
        }).collect(Collectors.toList());
    }

    @Transactional
    public void registerMassiveAttendance(AsistenciaBulkRequest request) {
        Actividad actividad = actividadRepository.findById(request.idActividad())
            .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada"));

        validateSchedule(actividad);

        for (UUID estudianteId : request.idEstudiantes()) {
            ActividadEstudiante ae = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(request.idActividad(), estudianteId)
                .orElseGet(() -> {
                    ActividadEstudiante newAe = new ActividadEstudiante();
                    newAe.setActividad(actividad);
                    newAe.setEstudiante(usuarioRepository.getReferenceById(estudianteId));
                    return newAe;
                });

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

        if (Boolean.TRUE.equals(ae.getAsistencia())) {
            ae.setHorasValidadas(ae.getActividad().getValorHoras());
            actividadEstudianteRepository.save(ae);
            auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                    "Actividad validada id=" + idActividadEstudiante
                    + ", horas=" + ae.getActividad().getValorHoras());
        }
    }

    private void validateSchedule(Actividad actividad) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        if (now.isBefore(actividad.getHoraInicio()) || now.isAfter(actividad.getHoraFin())) {
            throw new BadRequestException("No se puede registrar asistencia fuera del rango horario de la actividad");
        }
    }
}
