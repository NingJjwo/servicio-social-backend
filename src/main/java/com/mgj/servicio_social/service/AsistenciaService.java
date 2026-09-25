package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.asistencia.AsistenciaBulkRequest;
import com.mgj.servicio_social.dto.asistencia.StudentAttendanceResponse;
import com.mgj.servicio_social.event.AsistenciaInjustificadaEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Entidad;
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
        UUID entidadId = resolveEntidadSsId();

        List<ActividadEstudiante> actividadEstudiantes = actividadEstudianteRepository.findByActividad_Id(idActividad);
        Map<UUID, ActividadEstudiante> actividadEstudianteMap = actividadEstudiantes.stream()
                .collect(Collectors.toMap(registro -> registro.getEstudiante().getId(), registro -> registro));

        return postulacionRepository.findByOfertaEntidad_Entidad_IdAndEstadoTrueAndRechazadoFalse(entidadId).stream()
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

        List<ActividadEstudiante> registros = request.idEstudiantes().stream()
                .map(estudianteId -> registrarAsistenciaEstudiante(actividad, estudianteId, request.asistencia()))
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

    private ActividadEstudiante registrarAsistenciaEstudiante(Actividad actividad, UUID estudianteId, Boolean asistencia) {
        ActividadEstudiante registro = actividadEstudianteRepository.findByActividad_IdAndEstudiante_Id(actividad.getId(), estudianteId)
                .orElseGet(() -> newActividadEstudiante(actividad, estudianteId));
        registro.registrarAsistencia(asistencia);
        return registro;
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
        return Optional.ofNullable(usuario.getEntidadSs())
                .map(Entidad::getId)
                .orElseThrow(() -> new BadRequestException("El usuario no pertenece a una entidad receptora"));
    }

    private ActividadEstudiante newActividadEstudiante(Actividad actividad, UUID estudianteId) {
        return ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(usuarioRepository.getReferenceById(estudianteId))
                .build();
    }

    private void validateSchedule(Actividad actividad) {
        if (!actividad.estaDentroDelHorario(LocalDateTime.now())) {
            throw new BadRequestException("No se puede registrar asistencia fuera del rango horario de la actividad");
        }
    }
}