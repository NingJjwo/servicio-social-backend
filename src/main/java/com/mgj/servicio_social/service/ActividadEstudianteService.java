package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActividadEstudianteService {

    private final ActividadEstudianteRepository repository;
    private final ActividadRepository actividadRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ActividadEstudianteResponseDTO findById(UUID id) {
        return repository.findById(id)
                .map(this::convertToResponseDTO)
                .orElseThrow(() -> new RuntimeException("ActividadEstudiante no encontrada"));
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findByActividadId(UUID actividadId) {
        return repository.findByActividad_Id(actividadId).stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findByEstudianteId(UUID estudianteId) {
        return repository.findByEstudiante_Id(estudianteId).stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public ActividadEstudianteResponseDTO save(ActividadEstudianteRequestDTO dto) {
        Actividad actividad = actividadRepository.findById(dto.idActividad())
                .orElseThrow(() -> new RuntimeException("Actividad no encontrada"));
        Usuario estudiante = usuarioRepository.findById(dto.idEstudiante())
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));

        ActividadEstudiante entity = ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(estudiante)
                .archivoEvidencia(dto.archivoEvidencia())
                .retroalimentacionEst(dto.retroalimentacionEst())
                .asistencia(false)
                .build();

        return convertToResponseDTO(repository.save(entity));
    }

    @Transactional
    public ActividadEstudianteResponseDTO calificar(UUID id, BigDecimal calificacion, String observacion,
            String retroalimentacionEnt) {
        ActividadEstudiante entity = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ActividadEstudiante no encontrada"));

        entity.setCalificacion(calificacion);
        entity.setObservacion(observacion);
        entity.setRetroalimentacionEnt(retroalimentacionEnt);
        entity.setAsistencia(true);

        return convertToResponseDTO(repository.save(entity));
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }

    private ActividadEstudianteResponseDTO convertToResponseDTO(ActividadEstudiante entity) {
        return new ActividadEstudianteResponseDTO(
                entity.getId(),
                entity.getActividad().getId(),
                entity.getEstudiante().getId(),
                entity.getAsistencia(),
                entity.getObservacion(),
                entity.getArchivoEvidencia(),
                entity.getRetroalimentacionEst(),
                entity.getRetroalimentacionEnt(),
                entity.getCalificacion(),
                entity.getActividad().getValorHoras());
    }
}
