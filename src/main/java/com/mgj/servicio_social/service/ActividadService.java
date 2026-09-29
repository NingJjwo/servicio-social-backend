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
        return loadActividadVisible(id, token);
    }

    @Transactional(readOnly = true)
    public List<Actividad> findByOfertaEntidadId(UUID ofertaId, JwtAuthenticationToken token) {
        OfertaEntidad oferta = loadOfertaLegible(ofertaId, token);
        return repository.findByOfertaEntidad_Id(oferta.getId());
    }

    @Transactional
    public Actividad save(ActividadRequestDTO dto, JwtAuthenticationToken token) {
        OfertaEntidad oferta = loadOfertaVisible(dto.ofertaEntidad(), token);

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
        Actividad existing = loadActividadVisible(id, token);
        String tituloAnterior = existing.getTitulo();

        if (dto.ofertaEntidad() != null) {
            existing.setOfertaEntidad(loadOfertaVisible(dto.ofertaEntidad(), token));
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
        Actividad existing = loadActividadVisible(id, token);
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Actividad eliminada id=" + id + " titulo=" + existing.getTitulo());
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

    private OfertaEntidad loadOfertaVisible(UUID ofertaId, JwtAuthenticationToken token) {
        return ofertaEntidadRepository.findById(ofertaId)
                .filter(oferta -> esPropiaDeEntidad(oferta, token))
                .orElseThrow(() -> new ResourceNotFoundException("Oferta de entidad no encontrada con ID: " + ofertaId));
    }

    private OfertaEntidad loadOfertaLegible(UUID ofertaId, JwtAuthenticationToken token) {
        return ofertaEntidadRepository.findById(ofertaId)
                .filter(oferta -> esPropiaDeEntidad(oferta, token) || puedeLeerOfertaDeEstudiante(oferta, token))
                .orElseThrow(() -> new ResourceNotFoundException("Oferta de entidad no encontrada con ID: " + ofertaId));
    }

    private Actividad loadActividadVisible(UUID id, JwtAuthenticationToken token) {
        return repository.findById(id)
                .filter(actividad -> tokenExtractor.isAdmin(token)
                        || actividad.perteneceAEntidad(receptoraEntityIdOf(token)))
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + id));
    }

    private boolean esPropiaDeEntidad(OfertaEntidad oferta, JwtAuthenticationToken token) {
        return tokenExtractor.isAdmin(token)
                || oferta.getEntidad().getId().equals(receptoraEntityIdOf(token));
    }
}

