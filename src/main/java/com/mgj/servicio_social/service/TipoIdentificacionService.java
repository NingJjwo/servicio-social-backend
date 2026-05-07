package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TipoIdentificacionService {

    private final TipoIdentificacionRepository repository;

    @Transactional(readOnly = true)
    public List<TipoIdentificacion> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public TipoIdentificacion findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado con ID: " + id));
    }

    @Transactional
    public TipoIdentificacion save(TipoIdentificacion entity) {
        return repository.save(entity);
    }

    @Transactional
    public TipoIdentificacion update(UUID id, TipoIdentificacion entity) {
        TipoIdentificacion existing = findById(id);
        existing.setTipo(entity.getTipo());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
