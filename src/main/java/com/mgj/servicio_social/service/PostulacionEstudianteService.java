package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.PostulacionEstudianteId;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostulacionEstudianteService {

    private final PostulacionEstudianteRepository repository;

    @Transactional(readOnly = true)
    public List<PostulacionEstudiante> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public PostulacionEstudiante findById(PostulacionEstudianteId id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("PostulacionEstudiante no encontrada"));
    }

    @Transactional(readOnly = true)
    public List<PostulacionEstudiante> findByEstudianteId(UUID estudianteId) {
        return repository.findById_IdEstudiante(estudianteId);
    }

    @Transactional(readOnly = true)
    public List<PostulacionEstudiante> findByOfertaEntidadId(UUID ofertaId) {
        return repository.findById_IdOfertaEntSs(ofertaId);
    }

    @Transactional
    public PostulacionEstudiante save(PostulacionEstudiante entity) {
        if (entity.getId() != null && entity.getId().getId() == null) {
            entity.getId().setId(java.util.UUID.randomUUID());
        }
        return repository.save(entity);
    }

    @Transactional
    public PostulacionEstudiante update(PostulacionEstudianteId id, PostulacionEstudiante entity) {
        PostulacionEstudiante existing = findById(id);
        existing.setEstado(entity.getEstado());
        return repository.save(existing);
    }

    @Transactional
    public void delete(PostulacionEstudianteId id) {
        repository.deleteById(id);
    }
}
