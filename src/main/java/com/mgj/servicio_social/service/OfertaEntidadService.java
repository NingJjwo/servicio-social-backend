package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ofertaDTO.OfertaRequestDTO;
import com.mgj.servicio_social.dto.ofertaDTO.OfertaResponseDTO;
import com.mgj.servicio_social.event.NuevaPlazaPublicadaEvent;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfertaEntidadService {

    private static final Set<String> ESTADOS_OFERTA_EXCLUIDOS = Set.of(
            "SUSPENDIDA", "CANCELADA", "FINALIZADA", "SIN_CUPOS", "INACTIVA"
    );

    private final ImageService imageService;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    private final OfertaEntidadRepository repository;
    private final EntidadRepository entidadRepository;

    @Transactional(readOnly = true)
    public List<OfertaResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public OfertaResponseDTO findById(UUID id) {
        return repository.findById(id)
                .map(this::mapToResponseDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Oferta no encontrada con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDTO> findByEntidadSsId(UUID entidadId) {
        return repository.findByEntidad_Id(entidadId).stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public int contarCuposDisponibles(UUID idEntSs) {
        if (idEntSs == null) {
            return 0;
        }
        try {
            return repository.findByEntidad_Id(idEntSs).stream()
                    .filter(o -> o.getCupos() != null && o.getCupos() > 0)
                    .filter(o -> isOfertaActiva(o.getEstado()))
                    .mapToInt(OfertaEntidad::getCupos)
                    .sum();
        } catch (Exception e) {
            log.error("Error al contar cupos para entidad {}: {}", idEntSs, e.getMessage());
            return 0;
        }
    }

    @Transactional
    public int suspenderPlazasPorEntidad(UUID idEntSs) {
        if (idEntSs == null) {
            return 0;
        }
        List<OfertaEntidad> ofertas = new ArrayList<>();
        for (OfertaEntidad oferta : repository.findByEntidad_Id(idEntSs)) {
            if (!"SUSPENDIDA".equals(oferta.getEstado()) && !"FINALIZADA".equals(oferta.getEstado())) {
                oferta.setEstado("SUSPENDIDA");
                ofertas.add(oferta);
            }
        }
        repository.saveAll(ofertas);
        return ofertas.size();
    }

    @Transactional
    public OfertaResponseDTO save(OfertaRequestDTO dto) {
        Entidad entidad = resolverEntidad(dto.idEntidadSs());

        OfertaEntidad entity = buildOferta(dto, entidad);

        OfertaEntidad saved = repository.save(entity);
        OfertaResponseDTO result = mapToResponseDTO(saved);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Oferta creada: nombre=" + dto.nombre() + ", entidad=" + dto.idEntidadSs());

        eventPublisher.publishEvent(new NuevaPlazaPublicadaEvent(this, saved));
        return result;
    }

    @Transactional
    public OfertaResponseDTO update(UUID id, OfertaRequestDTO dto) {
        OfertaEntidad existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Oferta no encontrada con ID: " + id));

        actualizarEntidadSiIndicada(existing, dto);
        aplicarCambios(existing, dto);

        OfertaResponseDTO result = mapToResponseDTO(repository.save(existing));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Oferta actualizada id=" + id + " | estado: '" + existing.getEstado() + "'");
        return result;
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Oferta eliminada id=" + id);
    }

    private OfertaEntidad buildOferta(OfertaRequestDTO dto, Entidad entidad) {
        OfertaEntidad entity = new OfertaEntidad();
        entity.setEntidad(entidad);
        entity.setNombre(dto.nombre());
        entity.setDescripcion(dto.descripcion());
        entity.setFechaInicio(dto.fechaInicio());
        entity.setFechaFin(dto.fechaFin());
        entity.setCupos(dto.cupos());
        entity.setHorario(dto.horario());
        entity.setRequisitos(dto.requisitos());
        entity.setEstado(dto.estado());
        return entity;
    }

    private void actualizarEntidadSiIndicada(OfertaEntidad existing, OfertaRequestDTO dto) {
        if (dto.idEntidadSs() != null) {
            existing.setEntidad(resolverEntidad(dto.idEntidadSs()));
        }
    }

    private void aplicarCambios(OfertaEntidad existing, OfertaRequestDTO dto) {
        existing.setNombre(dto.nombre());
        existing.setDescripcion(dto.descripcion());
        existing.setFechaInicio(dto.fechaInicio());
        existing.setFechaFin(dto.fechaFin());
        existing.setCupos(dto.cupos());
        existing.setHorario(dto.horario());
        existing.setRequisitos(dto.requisitos());
        existing.setEstado(dto.estado());
    }

    private Entidad resolverEntidad(UUID idEntidadSs) {
        return entidadRepository.findById(idEntidadSs)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + idEntidadSs));
    }

    private OfertaResponseDTO mapToResponseDTO(OfertaEntidad entity) {
        Entidad entidad = entity.getEntidad();
        String imageUrl = entidad != null ? imageService.getImageUrl(entidad.getImage()) : null;

        return new OfertaResponseDTO(
                entity.getId(),
                imageUrl,
                entity.getNombre(),
                idEntidad(entidad),
                nombreEntidad(entidad),
                municipioEntidad(entidad),
                departamentoEntidad(entidad),
                entity.getDescripcion(),
                toTimestampOrNull(entity.getFechaInicio()),
                toTimestampOrNull(entity.getFechaFin()),
                entity.getCupos() != null ? entity.getCupos().intValue() : 0,
                entity.getHorario(),
                entity.getRequisitos(),
                entity.getEstado());
    }

    private Timestamp toTimestampOrNull(LocalDateTime fecha) {
        return fecha != null ? Timestamp.valueOf(fecha) : null;
    }

    private String nombreEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getNombre)
                .orElse("Sin entidad");
    }

    private UUID idEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getId)
                .orElse(null);
    }

    private String municipioEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getMunicipio)
                .map(Municipio::getNombre)
                .orElse("N/A");
    }

    private String departamentoEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getMunicipio)
                .map(Municipio::getDepartamento)
                .map(Departamento::getNombre)
                .orElse("N/A");
    }

    private boolean isOfertaActiva(String estado) {
        return estado == null || estado.isBlank() || !ESTADOS_OFERTA_EXCLUIDOS.contains(estado.toUpperCase(Locale.ROOT));
    }
}