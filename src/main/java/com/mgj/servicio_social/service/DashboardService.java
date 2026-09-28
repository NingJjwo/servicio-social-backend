package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.dashboard.DetalleEstudianteDTO;
import com.mgj.servicio_social.dto.dashboard.EstadisticasDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenDashboardDTO;
import com.mgj.servicio_social.dto.dashboard.SeguimientoEstudianteDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.export.DashboardExcelExporter;
import com.mgj.servicio_social.export.DashboardPdfExporter;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.VistaSeguimientoEstudiante;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.CertificadoTrazabilidadRepository;
import com.mgj.servicio_social.repository.DashboardRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final String[] NOMBRES_MESES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private final DashboardExcelExporter dashboardExcelExporter;
    private final DashboardPdfExporter dashboardPdfExporter;

    private final DashboardRepository dashboardRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final EntidadRepository entidadRepository;
    private final CertificadoTrazabilidadRepository certificadoTrazabilidadRepository;

    @Transactional(readOnly = true)
    public ResumenDashboardDTO getResumen(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        return buildResumenDTO(dashboardRepository.countByEstado(idEntEdu, coordinadorId));
    }

    @Transactional(readOnly = true)
    public List<SeguimientoEstudianteDTO> getSeguimiento(UUID coordinadorId, String grado, String busqueda) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        final String fGrado = (grado != null && grado.trim().isEmpty()) ? null : grado;
        final String fBusqueda = (busqueda != null && busqueda.trim().isEmpty()) ? null : busqueda;
        LocalDateTime ago = LocalDateTime.now().minusMonths(1);

        List<VistaSeguimientoEstudiante> estudiantes = obtenerEstudiantesSeguimiento(idEntEdu, coordinadorId).stream()
                .filter(seguimiento -> fGrado == null || fGrado.equalsIgnoreCase(seguimiento.getGrado()))
                .filter(seguimiento -> seguimiento.coincideConBusqueda(fBusqueda))
                .toList();

        Set<UUID> validados = estudiantesValidados(estudiantes);

        return estudiantes.stream()
                .map(seguimiento -> mapToSeguimientoDTO(seguimiento, ago, validados))
                .toList();
    }

    @Transactional(readOnly = true)
    public EstadisticasDashboardDTO getEstadisticas(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        return EstadisticasDashboardDTO.builder()
                .evolucionMensual(mapEvolucionMensual(dashboardRepository.getEvolucionMensual(idEntEdu)))
                .cumplimientoPorGrado(mapCumplimientoPorGrado(dashboardRepository.getPromedioCumplimientoPorGrado(idEntEdu)))
                .topEntidades(mapTopEntidades(dashboardRepository.getTopEntidades(idEntEdu)))
                .build();
    }

    @Transactional(readOnly = true)
    public DetalleEstudianteDTO getDetalleEstudiante(UUID id) {
        return construirDetalleEstudiante(usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + id)));
    }

    @Transactional(readOnly = true)
    public DetalleEstudianteDTO getDetalleEstudianteDeInstitucion(UUID id, UUID coordinadorId) {
        Usuario estudiante = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + id));
        validarPertenenciaInstitucion(coordinadorId, estudiante);
        return construirDetalleEstudiante(estudiante);
    }

    @Transactional
    public void updateMetaHoras(UUID coordinadorId, BigDecimal valor) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        Entidad entidad = entidadRepository.findById(idEntEdu)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + idEntEdu));
        entidad.setMetaHoras(valor.doubleValue());
        entidadRepository.save(entidad);
    }

    @Transactional(readOnly = true)
    public byte[] exportExcel(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        return dashboardExcelExporter.export(obtenerEstudiantesSeguimiento(idEntEdu, coordinadorId));
    }

    @Transactional(readOnly = true)
    public byte[] exportPdf(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        return dashboardPdfExporter.export(obtenerEstudiantesSeguimiento(idEntEdu, coordinadorId));
    }

    private List<VistaSeguimientoEstudiante> obtenerEstudiantesSeguimiento(UUID idEntEdu, UUID coordinadorId) {
        return dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(coordinadorId))
                .toList();
    }

    private ResumenDashboardDTO buildResumenDTO(List<Object[]> counts) {
        Map<String, Long> conteoPorEstado = agruparPorEstado(counts);

        long completados = conteoPorEstado.getOrDefault("Finalizado", 0L);
        long enProceso = conteoPorEstado.getOrDefault("En proceso", 0L);
        long sinIniciar = conteoPorEstado.getOrDefault("Iniciado", 0L);
        long total = conteoPorEstado.values().stream().mapToLong(Long::longValue).sum();

        return ResumenDashboardDTO.builder()
                .totalEstudiantes(total)
                .completados(completados)
                .enProceso(enProceso)
                .sinIniciar(sinIniciar)
                .porcentajeCumplimientoGlobal(calcularCumplimiento(completados, total))
                .build();
    }

    private Map<String, Long> agruparPorEstado(List<Object[]> counts) {
        return counts.stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> ((Number) row[1]).longValue(),
                        Long::sum
                ));
    }

    private double calcularCumplimiento(long completados, long total) {
        if (total == 0) {
            return 0.0;
        }
        return Math.round(((double) completados / total * 100.0) * 100.0) / 100.0;
    }

    private SeguimientoEstudianteDTO mapToSeguimientoDTO(VistaSeguimientoEstudiante seguimiento, LocalDateTime fechaLimiteAlerta, Set<UUID> validados) {
        double progreso = seguimiento.porcentajeProgreso();
        boolean alertaCritica = seguimiento.tieneAlertaCritica(fechaLimiteAlerta);
        boolean validado = validados.contains(seguimiento.getEstudianteId());

        return new SeguimientoEstudianteDTO(
                seguimiento.getEstudianteId(),
                seguimiento.getNombreCompleto(),
                seguimiento.getGrado(),
                seguimiento.getEntidadNombre() != null ? seguimiento.getEntidadNombre() : "Sin Asignar",
                seguimiento.getHorasValidadas(),
                seguimiento.getHorasTotales(),
                progreso,
                seguimiento.getEstado(),
                alertaCritica,
                validado,
                seguimiento.getUltimaActividad());
    }

    private Set<UUID> estudiantesValidados(List<VistaSeguimientoEstudiante> estudiantes) {
        Set<UUID> estudianteIds = estudiantes.stream()
                .map(VistaSeguimientoEstudiante::getEstudianteId)
                .collect(Collectors.toSet());
        if (estudianteIds.isEmpty()) {
            return Set.of();
        }
        return certificadoTrazabilidadRepository.findEstudianteIdsByEvento(estudianteIds, "VALIDADO_INSTITUCION");
    }

    private List<EstadisticasDashboardDTO.EvolucionMensual> mapEvolucionMensual(List<Object[]> rows) {
        return rows.stream()
                .map(row -> {
                    int mesNum = ((Number) row[0]).intValue();
                    String mesNombre = (mesNum >= 1 && mesNum <= 12) ? NOMBRES_MESES[mesNum - 1] : "Mes " + mesNum;
                    return new EstadisticasDashboardDTO.EvolucionMensual(mesNombre, ((Number) row[1]).doubleValue());
                })
                .toList();
    }

    private List<EstadisticasDashboardDTO.CumplimientoPorGrado> mapCumplimientoPorGrado(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new EstadisticasDashboardDTO.CumplimientoPorGrado((String) row[0], ((Double) row[1]).intValue()))
                .toList();
    }

    private List<EstadisticasDashboardDTO.TopEntidad> mapTopEntidades(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new EstadisticasDashboardDTO.TopEntidad(
                        (String) row[0],
                        ((Number) row[1]).doubleValue(),
                        ((Number) row[2]).longValue()
                ))
                .toList();
    }

    private List<DetalleEstudianteDTO.BitacoraItem> mapBitacora(List<ActividadEstudiante> activities) {
        return activities.stream()
                .sorted((primera, segunda) -> segunda.getActividad().getHoraInicio().compareTo(primera.getActividad().getHoraInicio()))
                .limit(10)
                .map(actividadEstudiante -> new DetalleEstudianteDTO.BitacoraItem(
                        actividadEstudiante.getActividad().getHoraInicio().format(DateTimeFormatter.ISO_DATE),
                        actividadEstudiante.getActividad().getTitulo(),
                        actividadEstudiante.getHorasValidadas() != null ? actividadEstudiante.getHorasValidadas().doubleValue() : 0.0,
                        actividadEstudiante.esValidada() ? "Validado" : "Inasistencia"
                ))
                .toList();
    }

    private UUID getEntidadEduId(UUID coordinadorId) {
        Usuario usuario = usuarioRepository.findById(coordinadorId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado en base de datos"));
        return usuario.idEntidadEducativa()
                .orElseThrow(() -> new BadRequestException("El usuario no tiene una institución educativa asignada"));
    }

    private DetalleEstudianteDTO construirDetalleEstudiante(Usuario estudiante) {
        List<ActividadEstudiante> activities = actividadEstudianteRepository.findByEstudiante_Id(estudiante.getId());

        DetalleEstudianteDTO.Perfil perfil = new DetalleEstudianteDTO.Perfil(estudiante.getIdentificacion(), estudiante.getCorreo(), estudiante.getTelefono());
        DetalleEstudianteDTO.EntidadInfo entidad = estudiante.getEntidadSs() != null
                ? new DetalleEstudianteDTO.EntidadInfo(estudiante.getEntidadSs().getNombre(), "Pendiente")
                : null;

        return DetalleEstudianteDTO.builder()
                .perfil(perfil)
                .entidad(entidad)
                .bitacoraReciente(mapBitacora(activities))
                .build();
    }

    private void validarPertenenciaInstitucion(UUID coordinadorId, Usuario estudiante) {
        Optional<UUID> institucionDelCoordinador = findEntidadEduId(coordinadorId);
        Optional<UUID> institucionDelEstudiante = Optional.ofNullable(estudiante.getEntidadEducativa())
                .map(Entidad::getId);
        if (institucionDelCoordinador.isPresent()
                && !institucionDelCoordinador.equals(institucionDelEstudiante)) {
            throw new AccessDeniedException("El estudiante pertenece a otra institución educativa");
        }
    }

    private Optional<UUID> findEntidadEduId(UUID coordinadorId) {
        return usuarioRepository.findById(coordinadorId).flatMap(Usuario::idEntidadEducativa);
    }
}
