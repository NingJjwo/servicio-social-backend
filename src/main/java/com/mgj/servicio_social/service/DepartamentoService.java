package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.repository.DepartamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartamentoService {

    private final DepartamentoRepository repository;

    @Transactional(readOnly = true)
    public List<Departamento> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Departamento findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Departamento no encontrado"));
    }

    @Transactional
    public Departamento save(Departamento entity) {
        return repository.save(entity);
    }

    @Transactional
    public Departamento update(UUID id, Departamento entity) {
        Departamento existing = findById(id);
        existing.setNombre(entity.getNombre());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
