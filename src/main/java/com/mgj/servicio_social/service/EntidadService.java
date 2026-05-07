package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.repository.EntidadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntidadService {

    private final EntidadRepository repository;

    @Transactional(readOnly = true)
    public List<Entidad> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Entidad findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Entidad> findByMunicipioId(UUID municipioId) {
        return repository.findByMunicipio_Id(municipioId);
    }

    @Transactional
    public Entidad save(Entidad entity) {
        return repository.save(entity);
    }

    @Transactional
    public Entidad update(UUID id, Entidad entity) {
        Entidad existing = findById(id);
        existing.setNit(entity.getNit());
        existing.setNombre(entity.getNombre());
        existing.setDireccion(entity.getDireccion());
        existing.setTelefono(entity.getTelefono());
        existing.setCaracter(entity.getCaracter());
        existing.setTipo(entity.getTipo());
        existing.setActivo(entity.getActivo());
        existing.setMunicipio(entity.getMunicipio());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
