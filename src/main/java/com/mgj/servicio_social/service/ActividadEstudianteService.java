package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.dto.ActividadDTO.CalificarRequestDTO;
import com.mgj.servicio_social.event.BitacoraRechazadaEvent;
import com.mgj.servicio_social.event.NuevaEvidenciaActividadEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActividadEstudianteService {

    private static final BigDecimal MIN_APPROVAL_GRADE = new BigDecimal("3.0");

    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;
    private final IFileStorageService fileStorageService;

    private final ActividadEstudianteRepository repository;
    private final ActividadRepository actividadRepository;
    private final UsuarioRepository usuarioRepository;

    @Value("${app.actividades-folder}")
    private String actividadesFolder;

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(ActividadEstudianteResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActividadEstudianteResponseDTO findById(UUID id) {
        return repository.findById(id)
                .map(ActividadEstudianteResponseDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findByActividadId(UUID actividadId) {
        return repository.findByActividad_Id(actividadId).stream()
                .map(ActividadEstudianteResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudianteResponseDTO> findByEstudianteId(UUID estudianteId) {
        return repository.findByEstudiante_Id(estudianteId).stream()
                .map(ActividadEstudianteResponseDTO::from)
                .toList();
    }

    @Transactional
    public ActividadEstudianteResponseDTO save(ActividadEstudianteRequestDTO dto) {
        if (repository.existsByActividad_IdAndEstudiante_Id(dto.idActividad(), dto.idEstudiante())) {
            throw new BadRequestException("El estudiante ya ha registrado evidencia para esta actividad");
        }

        ActividadEstudiante entity = buildEntity(dto);

        ActividadEstudiante saved = repository.save(entity);
        ActividadEstudianteResponseDTO result = ActividadEstudianteResponseDTO.from(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "ActividadEstudiante creada: actividad=" + dto.idActividad()
                + ", estudiante=" + dto.idEstudiante());

        eventPublisher.publishEvent(new NuevaEvidenciaActividadEvent(this, saved));
        return result;
    }

    @Transactional
    public ActividadEstudianteResponseDTO calificar(UUID id, CalificarRequestDTO dto) {
        ActividadEstudiante entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado con ID: " + id));

        BigDecimal calificacion = dto.calificacion();
        String observacion = dto.observacion();

        entity.setCalificacion(calificacion);
        entity.setObservacion(observacion);
        entity.setRetroalimentacionEnt(dto.retroalimentacionEnt());
        entity.setAsistencia(true);

        ActividadEstudiante saved = repository.save(entity);
        ActividadEstudianteResponseDTO result = ActividadEstudianteResponseDTO.from(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "ActividadEstudiante calificada id=" + id
                + " | calificacion=" + calificacion);

        if (isRejected(calificacion, observacion)) {
            eventPublisher.publishEvent(new BitacoraRechazadaEvent(this, saved, rejectionReason(observacion)));
        }

        return result;
    }

    @Transactional
    public void delete(UUID id) {
        ActividadEstudiante existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado con ID: " + id));
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "ActividadEstudiante eliminada id=" + id
                + " actividad=" + existing.getActividad().getId()
                + " estudiante=" + existing.getEstudiante().getId());
    }

    private ActividadEstudiante buildEntity(ActividadEstudianteRequestDTO dto) {
        Actividad actividad = resolveActividad(dto.idActividad());
        Usuario estudiante = resolveEstudiante(dto.idEstudiante());
        return ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(estudiante)
                .archivoEvidencia(guardarEvidencia(dto, actividad, estudiante))
                .retroalimentacionEst(dto.retroalimentacionEst())
                .asistencia(false)
                .build();
    }

    private Actividad resolveActividad(UUID id) {
        return actividadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + id));
    }

    private Usuario resolveEstudiante(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + id));
    }

    private String guardarEvidencia(ActividadEstudianteRequestDTO dto, Actividad actividad, Usuario estudiante) {
        MultipartFile archivo = dto.archivoEvidencia();
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        return guardarArchivo(archivo, actividad, estudiante);
    }

    private String guardarArchivo(MultipartFile file, Actividad actividad, Usuario estudiante) {
        String nombreBase = toCamelCase(actividad.getTitulo()) + estudiante.getIdentificacion();
        try {
            return fileStorageService.storeFile(file, actividadesFolder, nombreBase);
        } catch (RuntimeException e) {
            throw new BadRequestException("Error al guardar el archivo de evidencia", e);
        }
    }

    private boolean isRejected(BigDecimal calificacion, String observacion) {
        boolean failingGrade = calificacion != null && calificacion.compareTo(MIN_APPROVAL_GRADE) < 0;
        boolean hasObservation = observacion != null && !observacion.isBlank();
        return failingGrade || hasObservation;
    }

    private String rejectionReason(String observacion) {
        return observacion != null && !observacion.isBlank() ? observacion : "Calificación no satisfactoria";
    }

    private String toCamelCase(String text) {
        String normalized = normalizarTexto(text);
        if (normalized.isEmpty()) {
            return "";
        }

        String[] words = normalized.split("\\s+");
        StringBuilder result = new StringBuilder(words[0].toLowerCase());

        for (int i = 1; i < words.length; i++) {
            String word = words[i].toLowerCase();
            if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            }
        }
        return result.toString();
    }

    private String normalizarTexto(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9\\s]", "");
    }
}