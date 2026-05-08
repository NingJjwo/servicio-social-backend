package com.mgj.servicio_social.service;

import com.mgj.servicio_social.event.EntidadStatusChangedEvent;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.EntidadTrazabilidad;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.EntidadTrazabilidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntidadService {

    private final EntidadRepository repository;
    private final EntidadTrazabilidadRepository trazabilidadRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<Entidad> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Entidad findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Entidad> findByMunicipioId(UUID municipioId) {
        return repository.findByMunicipio_Id(municipioId);
    }

    @Transactional(readOnly = true)
    public List<Entidad> findByEstado(EstadoEntidad estado) {
        return repository.findByEstado(estado);
    }

    @Transactional(readOnly = true)
    public List<Entidad> findByTipo(String tipo) {
        return repository.findByTipo(tipo);
    }

    @Transactional(readOnly = true)
    public List<Entidad> findByTipoNot(String tipo) {
        return repository.findByTipoNot(tipo);
    }

    @Transactional
    public Entidad save(Entidad entity) {
        entity.setEstado(EstadoEntidad.PENDIENTE_VALIDACION);
        entity.setActivo(false);
        Entidad saved = repository.save(entity);
        saveTrazabilidad(saved, null, EstadoEntidad.PENDIENTE_VALIDACION, "Registro inicial");
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Entidad creada: nit=" + saved.getNit() + ", nombre=" + saved.getNombre());
        return saved;
    }

    @Transactional
    public Entidad update(UUID id, Entidad entity) {
        Entidad existing = findById(id);
        StringBuilder cambios = new StringBuilder("Entidad actualizada id=" + id);
        cambios.append(" | nombre: '").append(existing.getNombre()).append("'->'" ).append(entity.getNombre()).append("'");
        cambios.append(" | activo: '").append(existing.getActivo()).append("'->'" ).append(entity.getActivo()).append("'");
        existing.setNit(entity.getNit());
        existing.setNombre(entity.getNombre());
        existing.setDireccion(entity.getDireccion());
        existing.setTelefono(entity.getTelefono());
        existing.setCaracter(entity.getCaracter());
        existing.setTipo(entity.getTipo());
        existing.setActivo(entity.getActivo());
        existing.setMunicipio(entity.getMunicipio());
        existing.setRepresentanteLegal(entity.getRepresentanteLegal());
        existing.setUrlConvenio(entity.getUrlConvenio());
        existing.setUrlCertificados(entity.getUrlCertificados());
        Entidad saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION", cambios.toString());
        return saved;
    }

    @Transactional
    public Entidad aprobar(UUID id) {
        Entidad entity = findById(id);
        EstadoEntidad anterior = entity.getEstado();
        entity.setEstado(EstadoEntidad.ACTIVA);
        entity.setActivo(true);
        Entidad saved = repository.save(entity);

        String auditor = SecurityUtils.getCurrentUserEmail();
        saveTrazabilidad(saved, anterior, EstadoEntidad.ACTIVA, "Aprobación de registro");
        eventPublisher.publishEvent(new EntidadStatusChangedEvent(this, saved, anterior, null, auditor));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Entidad aprobada id=" + id + " | estado: '" + anterior + "'->'ACTIVA'");
        return saved;
    }

    @Transactional
    public Entidad rechazar(UUID id, String motivo) {
        Entidad entity = findById(id);
        EstadoEntidad anterior = entity.getEstado();
        entity.setEstado(EstadoEntidad.RECHAZADA);
        entity.setActivo(false);
        Entidad saved = repository.save(entity);

        String auditor = SecurityUtils.getCurrentUserEmail();
        saveTrazabilidad(saved, anterior, EstadoEntidad.RECHAZADA, motivo);
        eventPublisher.publishEvent(new EntidadStatusChangedEvent(this, saved, anterior, motivo, auditor));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Entidad rechazada id=" + id + " | motivo=" + motivo + " | estado: '" + anterior + "'->'RECHAZADA'");
        return saved;
    }

    @Transactional
    public Entidad suspender(UUID id, String motivo) {
        Entidad entity = findById(id);
        EstadoEntidad anterior = entity.getEstado();
        entity.setEstado(EstadoEntidad.SUSPENDIDA);
        entity.setActivo(false);
        Entidad saved = repository.save(entity);

        String auditor = SecurityUtils.getCurrentUserEmail();
        saveTrazabilidad(saved, anterior, EstadoEntidad.SUSPENDIDA, motivo);
        eventPublisher.publishEvent(new EntidadStatusChangedEvent(this, saved, anterior, motivo, auditor));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Entidad suspendida id=" + id + " | motivo=" + motivo + " | estado: '" + anterior + "'->'SUSPENDIDA'");
        return saved;
    }

    @Transactional
    public Entidad reactivar(UUID id) {
        Entidad entity = findById(id);
        EstadoEntidad anterior = entity.getEstado();
        entity.setEstado(EstadoEntidad.ACTIVA);
        entity.setActivo(true);
        Entidad saved = repository.save(entity);

        saveTrazabilidad(saved, anterior, EstadoEntidad.ACTIVA, "Reactivación de entidad");
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Entidad reactivada id=" + id + " | estado: '" + anterior + "'->'ACTIVA'");
        return saved;
    }

    private void saveTrazabilidad(Entidad entity, EstadoEntidad anterior, EstadoEntidad nuevo, String obs) {
        trazabilidadRepository.save(EntidadTrazabilidad.builder()
                .entidad(entity)
                .estadoAnterior(anterior)
                .estadoNuevo(nuevo)
                .observaciones(obs)
                .cambiadoPor(SecurityUtils.getCurrentUserEmail())
                .build());
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Entidad eliminada id=" + id);
    }
}
