package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradoService {

    private final GradoRepository gradoRepository;
    private final EntidadRepository entidadRepository;

    @Transactional(readOnly = true)
    public List<Grado> findByEntidadEdu(UUID idEntEdu) {
        return gradoRepository.findByEntidadEducativaId(idEntEdu);
    }

    @Transactional
    public Grado save(Grado grado, UUID idEntEdu) {
        Entidad entidad = entidadRepository.findById(idEntEdu)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad educativa no encontrada con ID: " + idEntEdu));
        grado.setEntidadEducativa(entidad);
        return gradoRepository.save(grado);
    }

    @Transactional
    public Grado update(UUID id, Grado details) {
        Grado grado = gradoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado con ID: " + id));
        grado.setNombre(details.getNombre());
        return gradoRepository.save(grado);
    }

    @Transactional
    public void delete(UUID id) {
        if (!gradoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Grado no encontrado con ID: " + id);
        }
        gradoRepository.deleteById(id);
    }
}
