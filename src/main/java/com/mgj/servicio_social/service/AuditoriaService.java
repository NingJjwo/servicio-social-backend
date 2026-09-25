package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaFilterDTO;
import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaResponseDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.export.AuditoriaExcelExporter;
import com.mgj.servicio_social.export.AuditoriaExporter;
import com.mgj.servicio_social.export.AuditoriaPdfExporter;
import com.mgj.servicio_social.model.Auditoria;
import com.mgj.servicio_social.repository.AuditoriaRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final UUID SISTEMA_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private final AuditoriaPdfExporter pdfExporter;
    private final AuditoriaExcelExporter excelExporter;

    private final AuditoriaRepository auditoriaRepository;

    @Transactional
    public void registrar(UUID idUsuario, String tipoCambio, String cambio) {
        try {
            UUID uid = resolverUsuario(idUsuario);
            String cambioTruncado = truncar(cambio, 255);

            Auditoria auditoria = Auditoria.builder()
                    .idUsuario(uid)
                    .tipoCambio(tipoCambio)
                    .cambio(cambioTruncado)
                    .fecha(LocalDateTime.now())
                    .build();

            auditoriaRepository.save(auditoria);
            log.debug("[AUDITORIA] {} | usuario={} | {}", tipoCambio, uid, cambioTruncado);
        } catch (Exception e) {
            log.error("[AUDITORIA] Error al registrar auditoría: {}", e.getMessage(), e);
        }
    }

    @Transactional
    public void registrar(String tipoCambio, String cambio) {
        registrar(SecurityUtils.getCurrentUserId(), tipoCambio, cambio);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findAll(Pageable pageable) {
        return auditoriaRepository.findAll(pageable).map(AuditoriaResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findByFiltros(AuditoriaFilterDTO filtros, Pageable pageable) {
        return auditoriaRepository.findAll(buildSpec(filtros), pageable).map(AuditoriaResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public List<AuditoriaResponseDTO> findByUsuario(UUID idUsuario) {
        return auditoriaRepository.findByIdUsuarioOrderByFechaDesc(idUsuario)
                .stream()
                .map(AuditoriaResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AuditoriaResponseDTO findById(UUID id) {
        return auditoriaRepository.findById(id)
                .map(AuditoriaResponseDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de auditoría no encontrado con ID: " + id));
    }

    @Transactional
    public AuditoriaResponseDTO revertir(UUID auditoriaId) {
        Auditoria original = auditoriaRepository.findById(auditoriaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registro de auditoría no encontrado con ID: " + auditoriaId));

        UUID adminId = SecurityUtils.getCurrentUserId();
        String detalle = String.format("REVERSIÓN del registro [%s] | tipo=%s | cambio='%s'",
                auditoriaId, original.getTipoCambio(), original.getCambio());

        Auditoria reversion = Auditoria.builder()
                .idUsuario(resolverUsuario(adminId))
                .tipoCambio("REVERSION")
                .cambio(truncar(detalle, 255))
                .fecha(LocalDateTime.now())
                .build();

        auditoriaRepository.save(reversion);
        log.info("[AUDITORIA] Reversión registrada por admin={} sobre registro={}", adminId, auditoriaId);
        return AuditoriaResponseDTO.from(reversion);
    }

    @Transactional(readOnly = true)
    public byte[] exportarPdf(AuditoriaFilterDTO filtros) {
        return export(filtros, pdfExporter);
    }

    @Transactional(readOnly = true)
    public byte[] exportarExcel(AuditoriaFilterDTO filtros) {
        return export(filtros, excelExporter);
    }

    private byte[] export(AuditoriaFilterDTO filtros, AuditoriaExporter exporter) {
        List<Auditoria> datos = auditoriaRepository.findAll(
                buildSpec(filtros),
                Sort.by(Sort.Direction.DESC, "fecha"));
        return exporter.export(datos);
    }

    private String truncar(String valor, int limite) {
        if (valor == null || valor.length() <= limite) {
            return valor;
        }
        return valor.substring(0, limite - 3) + "...";
    }

    private UUID resolverUsuario(UUID idUsuario) {
        return idUsuario != null ? idUsuario : SISTEMA_UUID;
    }

    private Specification<Auditoria> buildSpec(AuditoriaFilterDTO filtros) {
        return (root, query, cb) -> {
            if (query != null) query.orderBy(cb.desc(root.get("fecha")));
            if (filtros == null) return cb.conjunction();
            return cb.and(crearPredicados(cb, root, filtros).toArray(new Predicate[0]));
        };
    }

    private List<Predicate> crearPredicados(CriteriaBuilder cb, Root<Auditoria> root, AuditoriaFilterDTO filtros) {
        List<Predicate> predicates = new ArrayList<>();

        if (filtros.tipoCambio() != null && !filtros.tipoCambio().isBlank()) {
            predicates.add(cb.equal(
                    cb.lower(root.get("tipoCambio")),
                    filtros.tipoCambio().toLowerCase()));
        }
        if (filtros.idUsuario() != null) {
            predicates.add(cb.equal(root.get("idUsuario"), filtros.idUsuario()));
        }
        if (filtros.fechaDesde() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), filtros.fechaDesde()));
        }
        if (filtros.fechaHasta() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), filtros.fechaHasta()));
        }

        return predicates;
    }
}
