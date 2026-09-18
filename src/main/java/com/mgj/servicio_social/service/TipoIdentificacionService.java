package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TipoIdentificacionService {

    private final AuditoriaService auditoriaService;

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
        TipoIdentificacion saved = repository.save(entity);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "TipoIdentificacion creado: tipo=" + saved.getTipo());
        return saved;
    }

    @Transactional
    public TipoIdentificacion update(UUID id, TipoIdentificacion entity) {
        TipoIdentificacion existing = findById(id);
        String tipoAnterior = existing.getTipo();
        existing.setTipo(entity.getTipo());
        TipoIdentificacion saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "TipoIdentificacion actualizado id=" + id + " | tipo: '" + tipoAnterior + "'->'" + entity.getTipo() + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "TipoIdentificacion eliminado id=" + id);
    }
}
