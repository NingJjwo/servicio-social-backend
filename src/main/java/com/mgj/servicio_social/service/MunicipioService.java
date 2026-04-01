package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.repository.MunicipioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MunicipioService {

    private final MunicipioRepository repository;

    @Transactional(readOnly = true)
    public List<Municipio> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Municipio findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Municipio no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<Municipio> findByDepartamentoId(UUID departamentoId) {
        return repository.findByDepartamento_Id(departamentoId);
    }

    @Transactional
    public Municipio save(Municipio entity) {
        return repository.save(entity);
    }

    @Transactional
    public Municipio update(UUID id, Municipio entity) {
        Municipio existing = findById(id);
        existing.setNombre(entity.getNombre());
        existing.setDepartamento(entity.getDepartamento());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
