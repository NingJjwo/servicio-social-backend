package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.tipoIdentificacion.TipoIdentificacionRequest;
import com.mgj.servicio_social.exception.ConflictException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TipoIdentificacionService {

    private final AuditoriaService auditoriaService;

    private final TipoIdentificacionRepository repository;

    private final UsuarioRepository usuarioRepository;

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
    public TipoIdentificacion save(TipoIdentificacionRequest request) {
        String tipo = request.tipo().trim();
        validateTipoIsUnique(tipo, null);

        TipoIdentificacion saved = repository.save(TipoIdentificacion.builder().tipo(tipo).build());
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "TipoIdentificacion creado: tipo=" + saved.getTipo());
        return saved;
    }

    @Transactional
    public TipoIdentificacion update(UUID id, TipoIdentificacionRequest request) {
        TipoIdentificacion existing = findById(id);
        String previousTipo = existing.getTipo();
        String tipo = request.tipo().trim();
        validateTipoIsUnique(tipo, id);

        existing.setTipo(tipo);
        TipoIdentificacion saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "TipoIdentificacion actualizado id=" + id + " | tipo: '" + previousTipo + "'->'" + tipo + "'");
        return saved;
    }

    @Transactional
    public void delete(UUID id) {
        TipoIdentificacion existing = findById(id);
        if (usuarioRepository.existsByTipoIdentificacion_Id(id)) {
            throw new ConflictException("El tipo de identificación '" + existing.getTipo()
                    + "' no se puede eliminar porque está asignado a uno o más usuarios.");
        }

        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "TipoIdentificacion eliminado id=" + id);
    }

    private void validateTipoIsUnique(String tipo, UUID excludedId) {
        String candidateKey = comparisonKey(tipo);
        boolean duplicated = repository.findAll().stream()
                .filter(candidate -> !candidate.getId().equals(excludedId))
                .anyMatch(candidate -> comparisonKey(candidate.getTipo()).equals(candidateKey));

        if (duplicated) {
            throw new ConflictException("Ya existe un tipo de identificación equivalente a '" + tipo + "'.");
        }
    }

    private String comparisonKey(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}
