package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.repository.ActividadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActividadService {

    private final ActividadRepository repository;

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
    public Actividad save(Actividad entity) {
        return repository.save(entity);
    }

    @Transactional
    public Actividad update(UUID id, Actividad entity) {
        Actividad existing = findById(id);
        existing.setTitulo(entity.getTitulo());
        existing.setDescripcion(entity.getDescripcion());
        existing.setTipo(entity.getTipo());
        existing.setHoraInicio(entity.getHoraInicio());
        existing.setHoraFin(entity.getHoraFin());
        existing.setOfertaEntidad(entity.getOfertaEntidad());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
