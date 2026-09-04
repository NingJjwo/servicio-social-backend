package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ofertaDTO.OfertaRequestDTO;
import com.mgj.servicio_social.dto.ofertaDTO.OfertaResponseDTO;
import com.mgj.servicio_social.event.NuevaPlazaPublicadaEvent;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OfertaEntidadService {

    private final OfertaEntidadRepository repository;
    private final EntidadRepository entidadRepository;
    private final ImageService imageService;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<OfertaResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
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
                .collect(Collectors.toList());
    }

    @Transactional
    public OfertaResponseDTO save(OfertaRequestDTO dto) {
        Entidad entidad = entidadRepository.findById(dto.idEntidadSs())
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + dto.idEntidadSs()));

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

        if (dto.idEntidadSs() != null) {
            Entidad entidad = entidadRepository.findById(dto.idEntidadSs())
                    .orElseThrow(
                            () -> new ResourceNotFoundException("Entidad no encontrada con ID: " + dto.idEntidadSs()));
            existing.setEntidad(entidad);
        }

        existing.setNombre(dto.nombre());
        existing.setDescripcion(dto.descripcion());
        existing.setFechaInicio(dto.fechaInicio());
        existing.setFechaFin(dto.fechaFin());
        existing.setCupos(dto.cupos());
        existing.setHorario(dto.horario());
        existing.setRequisitos(dto.requisitos());
        existing.setEstado(dto.estado());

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

    private OfertaResponseDTO mapToResponseDTO(OfertaEntidad entity) {
        String nombreEntidad = "Sin entidad";
        String municipio = "N/A";
        String departamento = "N/A";
        String imageUrl = null;
        UUID idEntidad = null;

        if (entity.getEntidad() != null) {
            nombreEntidad = entity.getEntidad().getNombre();
            idEntidad = entity.getEntidad().getId();
            imageUrl = imageService.getImageUrl(entity.getEntidad().getImage());
            if (entity.getEntidad().getMunicipio() != null) {
                municipio = entity.getEntidad().getMunicipio().getNombre();
                if (entity.getEntidad().getMunicipio().getDepartamento() != null) {
                    departamento = entity.getEntidad().getMunicipio().getDepartamento().getNombre();
                }
            }
        }

        return new OfertaResponseDTO(
                entity.getId(),
                imageUrl,
                entity.getNombre(),
                idEntidad,
                nombreEntidad,
                municipio,
                departamento,
                entity.getDescripcion(),
                entity.getFechaInicio() != null ? Timestamp.valueOf(entity.getFechaInicio()) : null,
                entity.getFechaFin() != null ? Timestamp.valueOf(entity.getFechaFin()) : null,
                entity.getCupos() != null ? entity.getCupos().intValue() : 0,
                entity.getHorario(),
                entity.getRequisitos(),
                entity.getEstado());
    }
}
