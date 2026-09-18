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
import com.mgj.servicio_social.repository.ConvenioRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConvenioService {

    private final ConvenioMapper convenioMapper;
    private final IFileStorageService fileStorageService;
    private final OfertaEntidadService ofertaEntidadService;
    private final AuditoriaService auditoriaService;

    private final ConvenioRepository repository;
    private final EntidadRepository entidadRepository;

    @Value("${app.documentos-folder}")
    private String documentosFolder;

    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findAllConResumen() {
        return repository.findAll().stream()
                .map(convenioMapper::toResumenDTO)
                .filter(Objects::nonNull)
                .toList();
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
        return repository.findById(id)
                .map(convenioMapper::toDetalleDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Convenio no encontrado con el ID proporcionado"));
    }

    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findByEntidadEducativaId(UUID entidadEducativaId) {
        return repository.findByEntidadEducativa_Id(entidadEducativaId).stream()
                .map(convenioMapper::toResumenDTO)
                .filter(Objects::nonNull)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConvenioResumenDTO> findByEntidadSsId(UUID entidadSsId) {
        return repository.findByEntidadSs_Id(entidadSsId).stream()
                .map(convenioMapper::toResumenDTO)
                .filter(Objects::nonNull)
                .toList();
    }

    @Transactional
    public ConvenioResumenDTO registrar(ConvenioRequestDTO dto, MultipartFile archivo) {
        validarFechas(dto);
        EntidadesConvenio entidades = resolverEntidades(dto);

        String numContrato = resolverNumeroContrato(dto.contrato());
        String urlDocumento = guardarDocumento(archivo, numContrato, dto.urlDocumento());

        validarSolapamiento(dto);

        Convenio convenio = buildConvenio(dto, entidades, numContrato, urlDocumento);

        ConvenioResumenDTO result = convenioMapper.toResumenDTO(repository.save(convenio));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Convenio creado: contrato=" + numContrato
                + ", entEdu=" + dto.idEntEdu() + ", entSs=" + dto.idEntSs());
        return result;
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
        ConvenioResumenDTO result = convenioMapper.toResumenDTO(repository.save(existing));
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

    @Transactional(readOnly = true)
    public List<Convenio> findPorVencerEnDias(int dias) {
        LocalDate hoy = LocalDate.now();
        return repository.findByFechaFinBetweenAndActivo(hoy, hoy.plusDays(dias), true);
    }

    @Transactional(readOnly = true)
    public List<Convenio> findVencidosSinDesactivar() {
        return repository.findByFechaFinBeforeAndActivo(LocalDate.now(), true);
    }

    @Transactional
    public void vencerConvenio(Convenio convenio) {
        convenio.setActivo(false);
        repository.save(convenio);

        UUID idEntSs = convenio.getId().getIdEntSs();
        int plazasSuspendidas = ofertaEntidadService.suspenderPlazasPorEntidad(idEntSs);

        log.info("[Convenios] Convenio {} vencido. {} plaza(s) suspendida(s) de entidad {}",
                convenio.getContrato(), plazasSuspendidas, idEntSs);
        auditoriaService.registrar(null, "CAMBIO_ESTADO",
                "Convenio vencido automáticamente: contrato=" + convenio.getContrato()
                + " | " + plazasSuspendidas + " plazas suspendidas");
    }

    private EntidadesConvenio resolverEntidades(ConvenioRequestDTO dto) {
        Entidad entidadEdu = entidadRepository.findById(dto.idEntEdu())
                .orElseThrow(() -> new ResourceNotFoundException("Entidad educativa no encontrada con ID: " + dto.idEntEdu()));
        Entidad entidadSs = entidadRepository.findById(dto.idEntSs())
                .orElseThrow(() -> new ResourceNotFoundException("Entidad receptora no encontrada con ID: " + dto.idEntSs()));
        return new EntidadesConvenio(entidadEdu, entidadSs);
    }

    private Convenio buildConvenio(ConvenioRequestDTO dto, EntidadesConvenio entidades, String numContrato, String urlDocumento) {
        return Convenio.builder()
                .id(new ConvenioId(UUID.randomUUID(), dto.idEntEdu(), dto.idEntSs()))
                .contrato(numContrato)
                .fechaInicio(dto.fechaInicio())
                .fechaFin(dto.fechaFin())
                .activo(true)
                .urlDocumento(urlDocumento)
                .responsable(dto.responsable())
                .correoResponsable(dto.correoResponsable())
                .telefonoResponsable(dto.telefonoResponsable())
                .entidadEducativa(entidades.entidadEdu())
                .entidadSs(entidades.entidadSs())
                .build();
    }

    private void validarFechas(ConvenioRequestDTO dto) {
        if (dto.fechaFin().isBefore(dto.fechaInicio())) {
            throw new BadRequestException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }

    private String resolverNumeroContrato(String contrato) {
        return Optional.ofNullable(contrato)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .orElseGet(() -> "CONV-" + System.currentTimeMillis() % 100000);
    }

    private String guardarDocumento(MultipartFile archivo, String numContrato, String urlDocumento) {
        if (archivo == null || archivo.isEmpty()) {
            return urlDocumento;
        }
        String fileName = "convenio_" + numContrato.replaceAll("[^a-zA-Z0-9]", "_") + "_" + System.currentTimeMillis();
        String storedFileName = fileStorageService.storeFile(archivo, documentosFolder, fileName);
        return "/api/documentos/" + storedFileName;
    }

    private void validarSolapamiento(ConvenioRequestDTO dto) {
        boolean existeSolapamiento = repository.findActivosByEntidadSs(dto.idEntSs()).stream()
                .anyMatch(c -> solapaCon(c, dto));
        if (existeSolapamiento) {
            throw new ConflictException("Ya existe un convenio activo entre estas entidades con fechas solapadas");
        }
    }

    private boolean solapaCon(Convenio convenio, ConvenioRequestDTO dto) {
        return convenio.getId().getIdEntEdu().equals(dto.idEntEdu())
                && !convenio.getFechaFin().isBefore(dto.fechaInicio());
    }

    private record EntidadesConvenio(Entidad entidadEdu, Entidad entidadSs) {
    }
}