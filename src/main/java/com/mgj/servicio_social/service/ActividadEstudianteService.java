package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteRequestDTO;
import com.mgj.servicio_social.dto.ActividadDTO.ActividadEstudianteResponseDTO;
import com.mgj.servicio_social.event.BitacoraRechazadaEvent;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActividadEstudianteService {

    private final ActividadEstudianteRepository repository;
    private final ActividadRepository actividadRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.actividades-folder}")
    private String actividadesFolder;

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
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado con ID: " + id));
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
        if (repository.existsByActividad_IdAndEstudiante_Id(dto.idActividad(), dto.idEstudiante())) {
            throw new BadRequestException("El estudiante ya ha registrado evidencia para esta actividad");
        }

        Actividad actividad = actividadRepository.findById(dto.idActividad())
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + dto.idActividad()));
        Usuario estudiante = usuarioRepository.findById(dto.idEstudiante())
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + dto.idEstudiante()));

        String nombreArchivo = null;
        if (dto.archivoEvidencia() != null && !dto.archivoEvidencia().isEmpty()) {
            nombreArchivo = guardarArchivo(dto.archivoEvidencia(), actividad, estudiante);
        }

        ActividadEstudiante entity = ActividadEstudiante.builder()
                .actividad(actividad)
                .estudiante(estudiante)
                .archivoEvidencia(nombreArchivo)
                .retroalimentacionEst(dto.retroalimentacionEst())
                .asistencia(false)
                .build();

        ActividadEstudiante saved = repository.save(entity);
        ActividadEstudianteResponseDTO result = convertToResponseDTO(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "ActividadEstudiante creada: actividad=" + dto.idActividad()
                + ", estudiante=" + dto.idEstudiante());

        eventPublisher.publishEvent(new com.mgj.servicio_social.event.NuevaEvidenciaActividadEvent(this, saved));
        return result;
    }

    private String guardarArchivo(MultipartFile file, Actividad actividad, Usuario estudiante) {
        try {
            String extension = getFileExtension(file.getOriginalFilename());
            String nombreBase = toCamelCase(actividad.getTitulo()) + estudiante.getIdentificacion();
            String nombreFinal = nombreBase + (extension.isEmpty() ? "" : "." + extension);

            Path root = Paths.get(actividadesFolder);
            if (!Files.exists(root)) {
                Files.createDirectories(root);
            }

            Files.copy(file.getInputStream(), root.resolve(nombreFinal), StandardCopyOption.REPLACE_EXISTING);
            return nombreFinal;
        } catch (IOException e) {
            throw new BadRequestException("Error al guardar el archivo de evidencia: " + e.getMessage());
        }
    }

    private String toCamelCase(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9\\s]", "");

        String[] words = normalized.split("\\s+");
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            String word = words[i].toLowerCase();
            if (i > 0 && !word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            } else {
                result.append(word);
            }
        }
        return result.toString();
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    @Transactional
    public ActividadEstudianteResponseDTO calificar(UUID id, BigDecimal calificacion, String observacion,
            String retroalimentacionEnt) {
        ActividadEstudiante entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de actividad no encontrado con ID: " + id));

        entity.setCalificacion(calificacion);
        entity.setObservacion(observacion);
        entity.setRetroalimentacionEnt(retroalimentacionEnt);
        entity.setAsistencia(true);

        ActividadEstudiante saved = repository.save(entity);
        ActividadEstudianteResponseDTO result = convertToResponseDTO(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "ActividadEstudiante calificada id=" + id
                + " | calificacion=" + calificacion);

        if ((calificacion != null && calificacion.compareTo(new BigDecimal("3.0")) < 0) || (observacion != null && !observacion.isBlank())) {
            eventPublisher.publishEvent(new BitacoraRechazadaEvent(this, saved, observacion != null ? observacion : "Calificación no satisfactoria"));
        }

        return result;
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "ActividadEstudiante eliminada id=" + id);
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
