package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.convenioDTO.ConvenioDetalleDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioRequestDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioResumenDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ConflictException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.enums.EstadoConvenio;
import com.mgj.servicio_social.repository.ConvenioRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConvenioService {

    private static final Logger log = LoggerFactory.getLogger(ConvenioService.class);

    private final ConvenioRepository repository;
    private final EntidadRepository entidadRepository;
    private final OfertaEntidadRepository ofertaEntidadRepository;
    private final ImageService imageService;
    private final AuditoriaService auditoriaService;



    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findAllConResumen() {
        return repository.findAll().stream()
                .map(this::mapToResumenDTO)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Convenio> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Convenio findById(ConvenioId id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Convenio no encontrado con el ID proporcionado"));
    }



    @Transactional(readOnly = true)
    public ConvenioDetalleDTO findDetalleById(ConvenioId id) {
        Convenio convenio = findById(id);
        return mapToDetalleDTO(convenio);
    }

    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findByEntidadEducativaId(UUID entidadEducativaId) {
        return repository.findByEntidadEducativa_Id(entidadEducativaId).stream()
                .map(this::mapToResumenDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findByEntidadSsId(UUID entidadSsId) {
        return repository.findByEntidadSs_Id(entidadSsId).stream()
                .map(this::mapToResumenDTO)
                .collect(Collectors.toList());
    }



    @Value("${app.documentos-folder}")
    private String documentosFolder;

    @Transactional
    public ConvenioResumenDTO registrar(ConvenioRequestDTO dto, org.springframework.web.multipart.MultipartFile archivo) {
        if (dto.fechaFin().isBefore(dto.fechaInicio())) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }

        Entidad entidadEdu = entidadRepository.findById(dto.idEntEdu())
                .orElseThrow(() -> new ResourceNotFoundException("Entidad educativa no encontrada con ID: " + dto.idEntEdu()));
        Entidad entidadSs = entidadRepository.findById(dto.idEntSs())
                .orElseThrow(() -> new ResourceNotFoundException("Entidad receptora no encontrada con ID: " + dto.idEntSs()));

        String numContrato = (dto.contrato() != null && !dto.contrato().isBlank())
                ? dto.contrato().trim()
                : "CONV-" + System.currentTimeMillis() % 100000;

        // Guardar archivo si existe
        String urlDocumento = dto.urlDocumento();
        if (archivo != null && !archivo.isEmpty()) {
            urlDocumento = guardarArchivo(archivo, numContrato);
        }

        // Verificar que no haya un convenio activo vigente entre estas dos entidades
        // Lo hacemos después de consumir el archivo para evitar CONNECTION_RESET
        boolean existeSolapamiento = repository.findActivosByEntidadSs(dto.idEntSs()).stream()
                .anyMatch(c -> c.getId().getIdEntEdu().equals(dto.idEntEdu())
                        && !c.getFechaFin().isBefore(dto.fechaInicio()));
        if (existeSolapamiento) {
            throw new ConflictException("Ya existe un convenio activo entre estas entidades con fechas solapadas");
        }

        ConvenioId id = new ConvenioId(UUID.randomUUID(), dto.idEntEdu(), dto.idEntSs());
        Convenio convenio = Convenio.builder()
                .id(id)
                .contrato(numContrato)
                .fechaInicio(dto.fechaInicio())
                .fechaFin(dto.fechaFin())
                .activo(true)
                .urlDocumento(urlDocumento)
                .responsable(dto.responsable())
                .correoResponsable(dto.correoResponsable())
                .telefonoResponsable(dto.telefonoResponsable())
                .entidadEducativa(entidadEdu)
                .entidadSs(entidadSs)
                .build();

        ConvenioResumenDTO result = mapToResumenDTO(repository.save(convenio));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Convenio creado: contrato=" + numContrato
                + ", entEdu=" + dto.idEntEdu() + ", entSs=" + dto.idEntSs());
        return result;
    }

    private String guardarArchivo(org.springframework.web.multipart.MultipartFile file, String contrato) {
        try {
            String originalName = file.getOriginalFilename();
            String extension = "";
            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            
            String nombreFinal = "convenio_" + contrato.replaceAll("[^a-zA-Z0-9]", "_") + "_" + System.currentTimeMillis() + extension;

            java.nio.file.Path root = java.nio.file.Paths.get(documentosFolder);
            if (!java.nio.file.Files.exists(root)) {
                java.nio.file.Files.createDirectories(root);
            }

            java.nio.file.Files.copy(file.getInputStream(), root.resolve(nombreFinal), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return "/api/documentos/" + nombreFinal;
        } catch (java.io.IOException e) {
            throw new BadRequestException("Error al guardar el documento del convenio: " + e.getMessage());
        }
    }

    @Transactional
    public ConvenioResumenDTO update(ConvenioId id, ConvenioRequestDTO dto) {
        if (dto.fechaFin().isBefore(dto.fechaInicio())) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        Convenio existing = findById(id);
        if (dto.contrato() != null && !dto.contrato().isBlank()) {
            existing.setContrato(dto.contrato().trim());
        }
        existing.setFechaInicio(dto.fechaInicio());
        existing.setFechaFin(dto.fechaFin());
        existing.setUrlDocumento(dto.urlDocumento());
        existing.setResponsable(dto.responsable());
        existing.setCorreoResponsable(dto.correoResponsable());
        existing.setTelefonoResponsable(dto.telefonoResponsable());
        ConvenioResumenDTO result = mapToResumenDTO(repository.save(existing));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Convenio actualizado: contrato=" + existing.getContrato()
                + " | fechaFin: '" + id.getId() + "'");
        return result;
    }

    @Transactional
    public void delete(ConvenioId id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Convenio eliminado id=" + id.getId());
    }



    /** Convenios que vencen en los próximos {@code dias} días y aún están activos. */
    @Transactional(readOnly = true)
    public List<Convenio> findPorVencerEnDias(int dias) {
        LocalDate hoy = LocalDate.now();
        return repository.findByFechaFinBetweenAndActivo(hoy, hoy.plusDays(dias), true);
    }

    /** Convenios ya vencidos que siguen marcados como activos — para desactivación automática. */
    @Transactional(readOnly = true)
    public List<Convenio> findVencidosSinDesactivar() {
        return repository.findByFechaFinBeforeAndActivo(LocalDate.now(), true);
    }

    /**
     * Desactiva el convenio y suspende las plazas (ofertas) de la entidad receptora.
     * Reutiliza {@link OfertaEntidadRepository} para poner las plazas en estado SUSPENDIDA.
     */
    @Transactional
    public void vencerConvenio(Convenio convenio) {
        convenio.setActivo(false);
        repository.save(convenio);

        UUID idEntSs = convenio.getId().getIdEntSs();
        int plazasSuspendidas = ofertaEntidadRepository.findByEntidad_Id(idEntSs).stream()
                .filter(o -> !"SUSPENDIDA".equals(o.getEstado()) && !"FINALIZADA".equals(o.getEstado()))
                .peek(o -> o.setEstado("SUSPENDIDA"))
                .mapToInt(o -> { ofertaEntidadRepository.save(o); return 1; })
                .sum();

        log.info("[Convenios] Convenio {} vencido. {} plaza(s) suspendida(s) de entidad {}",
                convenio.getContrato(), plazasSuspendidas, idEntSs);
        auditoriaService.registrar(null, "CAMBIO_ESTADO",
                "Convenio vencido automáticamente: contrato=" + convenio.getContrato()
                + " | " + plazasSuspendidas + " plazas suspendidas");
    }



    /** Calcula el estado del convenio según la fecha actual. */
    private EstadoConvenio calcularEstado(Convenio c) {
        LocalDate hoy = LocalDate.now();
        if (c.getFechaFin().isBefore(hoy)) return EstadoConvenio.VENCIDO;
        if (c.getFechaFin().isBefore(hoy.plusDays(30))) return EstadoConvenio.POR_RENOVAR;
        return EstadoConvenio.ACTIVO;
    }

    private int contarCuposDisponibles(UUID idEntSs) {
        if (idEntSs == null) return 0;
        try {
            return ofertaEntidadRepository.findByEntidad_Id(idEntSs).stream()
                    .filter(o -> o.getCupos() != null && o.getCupos() > 0)
                    .filter(o -> {
                        String est = o.getEstado();
                        if (est == null || est.isBlank()) return true;
                        return !"SUSPENDIDA".equalsIgnoreCase(est)
                                && !"CANCELADA".equalsIgnoreCase(est)
                                && !"FINALIZADA".equalsIgnoreCase(est)
                                && !"SIN_CUPOS".equalsIgnoreCase(est)
                                && !"INACTIVA".equalsIgnoreCase(est);
                    })
                    .mapToInt(OfertaEntidad::getCupos)
                    .sum();
        } catch (Exception e) {
            log.error("Error al contar cupos para entidad {}: {}", idEntSs, e.getMessage());
            return 0;
        }
    }

    private ConvenioResumenDTO mapToResumenDTO(Convenio c) {
        try {
            if (c == null || c.getId() == null) {
                log.warn("Se encontró un convenio nulo o sin ID durante el listado");
                return null;
            }

            String nombreSs = "N/A";
            String municipio = "N/A";
            String tipo = "N/A";
            String image = null;

            try {
                if (c.getEntidadSs() != null) {
                    nombreSs = c.getEntidadSs().getNombre();
                    tipo = c.getEntidadSs().getTipo();
                    image = imageService.getImageUrl(c.getEntidadSs().getImage());
                    if (c.getEntidadSs().getMunicipio() != null) {
                        municipio = c.getEntidadSs().getMunicipio().getNombre();
                    }
                } else {
                    log.warn("Convenio {} no tiene entidad receptora (id_ent_ss)", c.getContrato());
                }
            } catch (Exception e) {
                log.warn("Error cargando detalles de entidad receptora para convenio {}: {}", c.getContrato(), e.getMessage());
            }

            String nombreEdu = "N/A";
            try {
                if (c.getEntidadEducativa() != null) {
                    nombreEdu = c.getEntidadEducativa().getNombre();
                }
            } catch (Exception e) {
                log.warn("Error cargando detalles de entidad educativa para convenio {}: {}", c.getContrato(), e.getMessage());
            }

            return new ConvenioResumenDTO(
                    c.getId().getId(),
                    c.getId().getIdEntEdu(),
                    c.getId().getIdEntSs(),
                    c.getContrato() != null ? c.getContrato() : "S/N",
                    c.getFechaInicio(),
                    c.getFechaFin(),
                    Boolean.TRUE.equals(c.getActivo()),
                    calcularEstado(c),
                    nombreSs,
                    nombreEdu,
                    municipio,
                    tipo,
                    image,
                    contarCuposDisponibles(c.getId().getIdEntSs())
            );
        } catch (Exception e) {
            log.error("ERROR CRÍTICO mapeando convenio {}: {}", c != null ? c.getContrato() : "null", e.getMessage(), e);
            // En lugar de lanzar excepción, devolvemos un objeto básico para no romper toda la lista
            return new ConvenioResumenDTO(
                    c != null && c.getId() != null ? c.getId().getId() : UUID.randomUUID(),
                    null, null, "ERROR DE DATOS", null, null, false, 
                    EstadoConvenio.VENCIDO, "Error", "Error", "N/A", "N/A", null, 0
            );
        }
    }

    private ConvenioDetalleDTO mapToDetalleDTO(Convenio c) {
        Entidad ss = c.getEntidadSs();
        String municipio = (ss != null && ss.getMunicipio() != null) ? ss.getMunicipio().getNombre() : "N/A";

        return new ConvenioDetalleDTO(
                c.getId().getId(),
                c.getId().getIdEntEdu(),
                c.getId().getIdEntSs(),
                c.getContrato(),
                c.getFechaInicio(),
                c.getFechaFin(),
                Boolean.TRUE.equals(c.getActivo()),
                calcularEstado(c),
                c.getUrlDocumento(),
                ss != null ? ss.getNombre() : "N/A",
                ss != null ? ss.getNit() : "N/A",
                ss != null ? ss.getDireccion() : "N/A",
                ss != null ? ss.getTelefono() : "N/A",
                ss != null ? ss.getTipo() : "N/A",
                municipio,
                ss != null ? ss.getRepresentanteLegal() : "N/A",
                ss != null ? imageService.getImageUrl(ss.getImage()) : null,
                c.getEntidadEducativa() != null ? c.getEntidadEducativa().getNombre() : "N/A",
                c.getResponsable(),
                c.getCorreoResponsable(),
                c.getTelefonoResponsable(),
                contarCuposDisponibles(c.getId().getIdEntSs())
        );
    }
}
