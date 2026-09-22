package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ActividadDTO.ActividadRequestDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActividadService {

    private final AuditoriaService auditoriaService;

    private final ActividadRepository repository;
    private final OfertaEntidadRepository ofertaEntidadRepository;

    @Transactional(readOnly = true)
    public List<Actividad> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Actividad findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Actividad> findByOfertaEntidadId(UUID ofertaId) {
        return repository.findByOfertaEntidad_Id(ofertaId);
    }

    @Transactional
    public Actividad save(ActividadRequestDTO dto) {
        OfertaEntidad oferta = ofertaEntidadRepository.findById(dto.ofertaEntidad())
                .orElseThrow(() -> new ResourceNotFoundException("Oferta de entidad no encontrada con ID: " + dto.ofertaEntidad()));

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
    public Actividad update(UUID id, ActividadRequestDTO dto) {
        Actividad existing = findById(id);
        String tituloAnterior = existing.getTitulo();

        if (dto.ofertaEntidad() != null) {
            OfertaEntidad oferta = ofertaEntidadRepository.findById(dto.ofertaEntidad())
                    .orElseThrow(() -> new ResourceNotFoundException("Oferta de entidad no encontrada con ID: " + dto.ofertaEntidad()));
            existing.setOfertaEntidad(oferta);
        }

        existing.setTitulo(dto.titulo());
        existing.setDescripcion(dto.descripcion());
        existing.setTipo(dto.tipo());
        existing.setValorHoras(dto.valorHoras());
        existing.setHoraInicio(dto.horaInicio());
        existing.setHoraFin(dto.horaFin());

        Actividad saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Actividad actualizada id=" + id + " | titulo: '" + tituloAnterior + "'->'" + dto.titulo() + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        Actividad existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Actividad no encontrada con ID: " + id));
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Actividad eliminada id=" + id + " titulo=" + existing.getTitulo());
    }
}

