package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.postulacionDTO.PostulacionRequestDTO;
import com.mgj.servicio_social.dto.postulacionDTO.PostulacionResponseDTO;
import com.mgj.servicio_social.event.PostulacionEstadoChangedEvent;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.enums.EstadoPostulacion;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.sql.Timestamp;

@Service
@RequiredArgsConstructor
public class PostulacionEstudianteService {

    private final PostulacionEstudianteRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final OfertaEntidadRepository ofertaEntidadRepository;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PostulacionResponseDTO findById(UUID id) {
        return repository.findById(id)
                .map(this::mapToResponseDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<PostulacionResponseDTO> findByEstudianteId(UUID estudianteId) {
        return repository.findByEstudianteId(estudianteId).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PostulacionResponseDTO> findByOfertaEntidadId(UUID ofertaId) {
        return repository.findByOfertaEntidadId(ofertaId).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public PostulacionResponseDTO save(PostulacionRequestDTO dto) {
        validarCamposObligatorios(dto);
        validarNoDuplicada(dto);

        PostulacionEstudiante entity = buildEntity(dto);

        PostulacionResponseDTO result = mapToResponseDTO(repository.save(entity));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Postulación creada: estudiante=" + dto.idEstudiante() + ", oferta=" + dto.idOfertaEntSs());
        return result;
    }

    @Transactional
    public PostulacionResponseDTO rechazarPostulacion(UUID id) {
        PostulacionEstudiante existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con ID: " + id));
        existing.rechazar();
        PostulacionEstudiante saved = repository.save(existing);
        PostulacionResponseDTO result = mapToResponseDTO(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Postulación rechazada id=" + id + ", estudiante=" + existing.getEstudiante().getId());

        eventPublisher.publishEvent(new PostulacionEstadoChangedEvent(this, saved, false));
        return result;
    }

    @Transactional
    public PostulacionResponseDTO aceptarPostulacion(UUID id) {
        PostulacionEstudiante existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con ID: " + id));

        existing.setEstado(true);
        existing.setRechazado(false);
        existing.setFechaAceptado(new Timestamp(System.currentTimeMillis()));

        OfertaEntidad oferta = existing.getOfertaEntidad();
        decrementarCupo(oferta);

        PostulacionEstudiante saved = repository.save(existing);

        rechazarOtrasPostulaciones(id, saved.getEstudiante());

        PostulacionResponseDTO result = mapToResponseDTO(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Postulación aceptada id=" + id + ", estudiante=" + saved.getEstudiante().getId()
                + ", oferta=" + (oferta != null ? oferta.getId() : "N/A"));

        eventPublisher.publishEvent(new PostulacionEstadoChangedEvent(this, saved, true));
        return result;
    }

    private void validarCamposObligatorios(PostulacionRequestDTO dto) {
        if (dto.idEstudiante() == null || dto.idOfertaEntSs() == null) {
            throw new BadRequestException("El estudiante y la oferta son obligatorios");
        }
    }

    private void validarNoDuplicada(PostulacionRequestDTO dto) {
        boolean yaPostulado = repository.findByEstudianteId(dto.idEstudiante()).stream()
                .anyMatch(p -> esPostulacionActivaAOferta(p, dto.idOfertaEntSs()));
        if (yaPostulado) {
            throw new BadRequestException("El estudiante ya se encuentra postulado a esta oferta");
        }
    }

    private PostulacionEstudiante buildEntity(PostulacionRequestDTO dto) {
        PostulacionEstudiante entity = new PostulacionEstudiante();
        entity.setEstado(false);
        entity.setFechaAceptado(null);
        entity.setRechazado(false);

        Usuario estudiante = usuarioRepository.findById(dto.idEstudiante())
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + dto.idEstudiante()));
        entity.setEstudiante(estudiante);

        OfertaEntidad oferta = ofertaEntidadRepository.findById(dto.idOfertaEntSs())
                .orElseThrow(() -> new ResourceNotFoundException("Oferta no encontrada con ID: " + dto.idOfertaEntSs()));
        entity.setOfertaEntidad(oferta);
        return entity;
    }

    private boolean esPostulacionActivaAOferta(PostulacionEstudiante postulacion, UUID ofertaId) {
        return postulacion.getOfertaEntidad().getId().equals(ofertaId)
                && postulacion.estadoActual() != EstadoPostulacion.RECHAZADA;
    }

    private void decrementarCupo(OfertaEntidad oferta) {
        if (oferta == null || oferta.getCupos() <= 0) {
            return;
        }
        oferta.setCupos(oferta.getCupos() - 1);
        if (oferta.getCupos() == 0) {
            oferta.setEstado("SIN_CUPOS");
        }
        ofertaEntidadRepository.save(oferta);
    }

    private void rechazarOtrasPostulaciones(UUID idAceptada, Usuario estudiante) {
        if (estudiante == null) {
            return;
        }
        repository.findByEstudianteId(estudiante.getId()).stream()
                .filter(p -> !p.getId().equals(idAceptada))
                .forEach(p -> {
                    p.rechazar();
                    repository.save(p);
                });
    }

    private PostulacionResponseDTO mapToResponseDTO(PostulacionEstudiante entity) {
        String nombreFinal = Optional.ofNullable(entity.getOfertaEntidad())
                .map(oferta -> nombreEntidadOferta(oferta) + " · " + oferta.getNombre())
                .orElse(null);

        return new PostulacionResponseDTO(
                entity.getId(),
                entity.getEstudiante().getId(),
                entity.getOfertaEntidad().getId(),
                nombreFinal,
                entity.getEstado(),
                entity.getFechaAceptado(),
                entity.getRechazado());
    }

    private String nombreEntidadOferta(OfertaEntidad oferta) {
        return Optional.ofNullable(oferta.getEntidad())
                .map(Entidad::getNombre)
                .orElse("Entidad desconocida");
    }
}
