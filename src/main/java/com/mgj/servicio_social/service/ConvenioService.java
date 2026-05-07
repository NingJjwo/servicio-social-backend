package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.repository.ConvenioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConvenioService {

    private final ConvenioRepository repository;

    @Transactional(readOnly = true)
    public List<Convenio> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Convenio findById(ConvenioId id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Convenio no encontrado con ID proporcionado"));
    }

    @Transactional(readOnly = true)
    public List<Convenio> findByEntidadEducativaId(UUID entidadEducativaId) {
        return repository.findByEntidadEducativa_Id(entidadEducativaId);
    }
    
    @Transactional(readOnly = true)
    public List<Convenio> findByEntidadSsId(UUID entidadSsId) {
        return repository.findByEntidadSs_Id(entidadSsId);
    }

    @Transactional
    public Convenio save(Convenio entity) {
        if (entity.getId() != null && entity.getId().getId() == null) {
            entity.getId().setId(java.util.UUID.randomUUID());
        }
        return repository.save(entity);
    }

    @Transactional
    public Convenio update(ConvenioId id, Convenio entity) {
        Convenio existing = findById(id);
        existing.setContrato(entity.getContrato());
        existing.setFechaInicio(entity.getFechaInicio());
        existing.setFechaFin(entity.getFechaFin());
        existing.setActivo(entity.getActivo());
        return repository.save(existing);
    }

    @Transactional
    public void delete(ConvenioId id) {
        repository.deleteById(id);
    }
}
