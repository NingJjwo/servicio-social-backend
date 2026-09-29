package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import com.mgj.servicio_social.util.TokenPrincipalExtractor;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradoService {

    private final AuditoriaService auditoriaService;

    private final CurrentUserService currentUserService;
    private final TokenPrincipalExtractor tokenExtractor;

    private final GradoRepository gradoRepository;
    private final EntidadRepository entidadRepository;

    @Transactional(readOnly = true)
    public List<Grado> findByEntidadEdu(UUID idEntEdu) {
        return gradoRepository.findByEntidadEducativaId(idEntEdu);
    }

    @Transactional
    public Grado save(String nombre, UUID idEntEdu) {
        Entidad entidad = entidadRepository.findById(idEntEdu)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad educativa no encontrada con ID: " + idEntEdu));
        Grado saved = gradoRepository.save(Grado.builder()
                .nombre(nombre)
                .entidadEducativa(entidad)
                .build());
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Grado creado: nombre=" + saved.getNombre() + ", entidad=" + idEntEdu);
        return saved;
    }

    @Transactional
    public Grado update(UUID id, String nombre, JwtAuthenticationToken token) {
        Grado grado = loadGradoVisible(id, token);
        String nombreAnterior = grado.getNombre();
        grado.setNombre(nombre);
        Grado saved = gradoRepository.save(grado);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Grado actualizado id=" + id + " | nombre: '" + nombreAnterior + "'->'" + nombre + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id, JwtAuthenticationToken token) {
        Grado grado = loadGradoVisible(id, token);
        gradoRepository.delete(grado);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Grado eliminado id=" + id);
    }

    private Grado loadGradoVisible(UUID id, JwtAuthenticationToken token) {
        return gradoRepository.findById(id)
                .filter(grado -> esDeEntidadEducativaDelCaller(grado, token))
                .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado con ID: " + id));
    }

    private boolean esDeEntidadEducativaDelCaller(Grado grado, JwtAuthenticationToken token) {
        if (tokenExtractor.isAdmin(token)) {
            return true;
        }
        return grado.getEntidadEducativa().getId().equals(currentUserService.getEntidadEducativaId(token));
    }
}
