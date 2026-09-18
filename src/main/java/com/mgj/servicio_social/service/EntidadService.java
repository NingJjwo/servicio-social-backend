package com.mgj.servicio_social.service;

import com.mgj.servicio_social.event.EntidadStatusChangedEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.EntidadTrazabilidad;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.EntidadTrazabilidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntidadService {

    private final EntidadRepository repository;
    private final EntidadTrazabilidadRepository trazabilidadRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditoriaService auditoriaService;

    @Value("${app.image-folder}")
    private String imageFolder;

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
        cambios.append(" | nombre: '").append(existing.getNombre()).append("'->'").append(entity.getNombre())
                .append("'");
        cambios.append(" | activo: '").append(existing.getActivo()).append("'->'").append(entity.getActivo())
                .append("'");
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
        if (entity.getImage() != null) {
            existing.setImage(entity.getImage());
        }
        Entidad saved = repository.save(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION", cambios.toString());
        return saved;
    }

    @Transactional
    public Entidad guardarImagen(UUID id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("El archivo de imagen no puede estar vacío");
        }

        Entidad existing = findById(id);

        try {
            String extension = getFileExtension(file.getOriginalFilename());
            String nombreBase = existing.getNombre() != null ? existing.getNombre().trim() : "entidad_" + id;
            String nombreFinal = nombreBase + (extension.isEmpty() ? "" : "." + extension);

            Path root = Paths.get(imageFolder);
            if (!Files.exists(root)) {
                Files.createDirectories(root);
            }

            Files.copy(file.getInputStream(), root.resolve(nombreFinal), StandardCopyOption.REPLACE_EXISTING);

            String imageUrl = nombreFinal;
            existing.setImage(imageUrl);
            Entidad saved = repository.save(existing);

            auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                    "Imagen actualizada para entidad: " + saved.getNombre() + " (url: " + imageUrl + ")");

            return saved;
        } catch (IOException e) {
            throw new BadRequestException("Error al guardar la imagen de la entidad: " + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    @Transactional
    public Entidad aprobar(UUID id) {
        return cambiarEstado(id, EstadoEntidad.ACTIVA, true,
                "Aprobación de registro", null, true,
                "Entidad aprobada");
    }

    @Transactional
    public Entidad rechazar(UUID id, String motivo) {
        return cambiarEstado(id, EstadoEntidad.RECHAZADA, false,
                motivo, motivo, true,
                "Entidad rechazada");
    }

    @Transactional
    public Entidad suspender(UUID id, String motivo) {
        return cambiarEstado(id, EstadoEntidad.SUSPENDIDA, false,
                motivo, motivo, true,
                "Entidad suspendida");
    }

    @Transactional
    public Entidad reactivar(UUID id) {
        return cambiarEstado(id, EstadoEntidad.ACTIVA, true,
                "Reactivación de entidad", null, false,
                "Entidad reactivada");
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Entidad eliminada id=" + id);
    }

    private Entidad cambiarEstado(UUID id, EstadoEntidad nuevoEstado, boolean activo,
            String observacionTrazabilidad, String motivoEvento, boolean publicarEvento,
            String accionAuditoria) {
        Entidad entity = findById(id);
        EstadoEntidad anterior = entity.getEstado();
        entity.setEstado(nuevoEstado);
        entity.setActivo(activo);
        Entidad saved = repository.save(entity);

        String auditor = SecurityUtils.getCurrentUserEmail();
        saveTrazabilidad(saved, anterior, nuevoEstado, observacionTrazabilidad);
        if (publicarEvento) {
            eventPublisher.publishEvent(new EntidadStatusChangedEvent(this, saved, anterior, motivoEvento, auditor));
        }
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                accionAuditoria + " id=" + id
                        + (motivoEvento != null ? " | motivo=" + motivoEvento : "")
                        + " | estado: '" + anterior + "'->'" + nuevoEstado + "'");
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
}
