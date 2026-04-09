package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ActividadEstudianteService {

    private final ActividadEstudianteRepository repository;

    @Transactional(readOnly = true)
    public List<ActividadEstudiante> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public ActividadEstudiante findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ActividadEstudiante no encontrada"));
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudiante> findByActividadId(UUID actividadId) {
        return repository.findByActividad_Id(actividadId);
    }

    @Transactional(readOnly = true)
    public List<ActividadEstudiante> findByEstudianteId(UUID estudianteId) {
        return repository.findByEstudiante_Id(estudianteId);
    }

    @Transactional
    public ActividadEstudiante save(ActividadEstudiante entity) {
        return repository.save(entity);
    }

    @Transactional
    public ActividadEstudiante update(UUID id, ActividadEstudiante entity) {
        ActividadEstudiante existing = findById(id);
        existing.setAsistencia(entity.getAsistencia());
        existing.setObservacion(entity.getObservacion());
        existing.setArchivoEvidencia(entity.getArchivoEvidencia());
        existing.setRetroalimentacionEst(entity.getRetroalimentacionEst());
        existing.setRetroalimentacionEnt(entity.getRetroalimentacionEnt());
        existing.setCalificacion(entity.getCalificacion());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
