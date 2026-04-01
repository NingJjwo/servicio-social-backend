package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OfertaEntidadService {

    private final OfertaEntidadRepository repository;

    @Transactional(readOnly = true)
    public List<OfertaEntidad> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public OfertaEntidad findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("OfertaEntidad no encontrada"));
    }

    @Transactional(readOnly = true)
    public List<OfertaEntidad> findByEntidadSsId(UUID entidadId) {
        return repository.findByEntidad_Id(entidadId);
    }

    @Transactional
    public OfertaEntidad save(OfertaEntidad entity) {
        return repository.save(entity);
    }

    @Transactional
    public OfertaEntidad update(UUID id, OfertaEntidad entity) {
        OfertaEntidad existing = findById(id);
        existing.setEntidad(entity.getEntidad());
        existing.setNombre(entity.getNombre());
        existing.setDescripcion(entity.getDescripcion());
        existing.setFechaInicio(entity.getFechaInicio());
        existing.setFechaFin(entity.getFechaFin());
        existing.setCupos(entity.getCupos());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
