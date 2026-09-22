package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradoService {

    private final AuditoriaService auditoriaService;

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
        Grado saved = gradoRepository.save(grado);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Grado creado: nombre=" + saved.getNombre() + ", entidad=" + idEntEdu);
        return saved;
    }

    @Transactional
    public Grado update(UUID id, Grado details) {
        Grado grado = gradoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado con ID: " + id));
        String nombreAnterior = grado.getNombre();
        grado.setNombre(details.getNombre());
        Grado saved = gradoRepository.save(grado);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Grado actualizado id=" + id + " | nombre: '" + nombreAnterior + "'->'" + details.getNombre() + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        if (!gradoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Grado no encontrado con ID: " + id);
        }
        gradoRepository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Grado eliminado id=" + id);
    }
}
