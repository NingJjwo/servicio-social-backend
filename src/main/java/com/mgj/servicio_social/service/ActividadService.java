package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadRequestDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import com.mgj.servicio_social.util.TokenPrincipalExtractor;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActividadService {

    private static final String SIN_PERMISOS = "No tiene permisos sobre esta actividad";

    private final AuditoriaService auditoriaService;
    private final CurrentUserService currentUserService;
    private final TokenPrincipalExtractor tokenExtractor;

    private final ActividadRepository repository;
    private final OfertaEntidadRepository ofertaEntidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;

    @Transactional(readOnly = true)
    public List<Actividad> findAll(JwtAuthenticationToken token) {
        if (tokenExtractor.isAdmin(token)) {
            return repository.findAll();
        }
        UUID entidadId = receptoraEntityIdOf(token);
        if (entidadId == null) {
            throw new AccessDeniedException(SIN_PERMISOS);
        }
        return repository.findByOfertaEntidad_Entidad_Id(entidadId);
    }

    @Transactional(readOnly = true)
    public Actividad findById(UUID id, JwtAuthenticationToken token) {
        Actividad actividad = loadActividad(id);
        validateOwnership(actividad, token);
        return actividad;
    }

    @Transactional(readOnly = true)
    public List<Actividad> findByOfertaEntidadId(UUID ofertaId, JwtAuthenticationToken token) {
        OfertaEntidad oferta = loadOferta(ofertaId);
        if (!puedeLeerOfertaDeEstudiante(oferta, token)) {
            validateOfertaOwnership(oferta, token);
        }
        return repository.findByOfertaEntidad_Id(ofertaId);
    }

    @Transactional
    public Actividad save(ActividadRequestDTO dto, JwtAuthenticationToken token) {
        OfertaEntidad oferta = loadOferta(dto.ofertaEntidad());
        validateOfertaOwnership(oferta, token);

        Actividad entity = Actividad.builder()
                .titulo(dto.titulo())
                .descripcion(dto.descripcion())
                .tipo(dto.tipo())
                .valorHoras(dto.valorHoras())
                .horaInicio(dto.horaInicio())
                .horaFin(dto.horaFin())
                .ofertaEntidad(oferta)
                .build();

        Actividad saved = repository.save(entity);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Actividad creada: titulo=" + saved.getTitulo() + ", id=" + saved.getId());
        return saved;
    }

    @Transactional
    public Actividad update(UUID id, ActividadRequestDTO dto, JwtAuthenticationToken token) {
        Actividad existing = loadActividad(id);
        validateOwnership(existing, token);
        String tituloAnterior = existing.getTitulo();

        if (dto.ofertaEntidad() != null) {
            OfertaEntidad oferta = loadOferta(dto.ofertaEntidad());
            validateOfertaOwnership(oferta, token);
            existing.setOfertaEntidad(oferta);
        }

        existing.actualizar(dto.titulo(), dto.descripcion(), dto.tipo(),
                dto.valorHoras(), dto.horaInicio(), dto.horaFin());

        Actividad saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Actividad actualizada id=" + id + " | titulo: '" + tituloAnterior + "'->'" + dto.titulo() + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id, JwtAuthenticationToken token) {
        Actividad existing = loadActividad(id);
        validateOwnership(existing, token);
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Actividad eliminada id=" + id + " titulo=" + existing.getTitulo());
    }

    private void validateOwnership(Actividad actividad, JwtAuthenticationToken token) {
        if (tokenExtractor.isAdmin(token)) {
            return;
        }
        if (!actividad.perteneceAEntidad(receptoraEntityIdOf(token))) {
            throw new AccessDeniedException(SIN_PERMISOS);
        }
    }

    private void validateOfertaOwnership(OfertaEntidad oferta, JwtAuthenticationToken token) {
        if (tokenExtractor.isAdmin(token)) {
            return;
        }
        if (!oferta.getEntidad().getId().equals(receptoraEntityIdOf(token))) {
            throw new AccessDeniedException(SIN_PERMISOS);
        }
    }

    private boolean puedeLeerOfertaDeEstudiante(OfertaEntidad oferta, JwtAuthenticationToken token) {
        if (!tokenExtractor.isEstudiante(token)) {
            return false;
        }
        UUID estudianteId = currentUserService.getUserId(token);
        return postulacionRepository.findByEstudiante_IdAndOfertaEntidad_Id(estudianteId, oferta.getId())
                .stream()
                .anyMatch(p -> p.esVigenteParaOferta(oferta.getId()));
    }

    private UUID receptoraEntityIdOf(JwtAuthenticationToken token) {
        return currentUserService.findEntidadReceptoraId(currentUserService.getUserId(token))
                .orElse(null);
    }

    private OfertaEntidad loadOferta(UUID ofertaId) {
        return ofertaEntidadRepository.findById(ofertaId)
                .orElseThrow(() -> new ResourceNotFoundException("Oferta de entidad no encontrada con ID: " + ofertaId));
    }

    private Actividad loadActividad(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + id));
    }
}

