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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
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

        String busquedaLower = fBusqueda != null ? fBusqueda.toLowerCase() : null;
        List<VistaSeguimientoEstudiante> estudiantes = obtenerEstudiantesSeguimiento(idEntEdu, coordinadorId).stream()
                .filter(v -> fGrado == null || fGrado.equalsIgnoreCase(v.getGrado()))
                .filter(v -> fBusqueda == null || matchesBusqueda(v, fBusqueda, busquedaLower))
                .toList();

        Set<UUID> validados = estudiantesValidados(estudiantes);

        return estudiantes.stream()
                .map(v -> mapToSeguimientoDTO(v, ago, validados))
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
        Usuario u = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + id));
        List<ActividadEstudiante> activities = actividadEstudianteRepository.findByEstudiante_Id(id);

        DetalleEstudianteDTO.Perfil perfil = new DetalleEstudianteDTO.Perfil(u.getIdentificacion(), u.getCorreo(), u.getTelefono());
        DetalleEstudianteDTO.EntidadInfo entidad = u.getEntidadSs() != null
                ? new DetalleEstudianteDTO.EntidadInfo(u.getEntidadSs().getNombre(), "Pendiente")
                : null;

        return DetalleEstudianteDTO.builder()
                .perfil(perfil)
                .entidad(entidad)
                .bitacoraReciente(mapBitacora(activities))
                .build();
    }

    @Transactional
    public void updateMetaHoras(UUID coordinadorId, String valor) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        Entidad entidad = entidadRepository.findById(idEntEdu)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + idEntEdu));
        try {
            entidad.setMetaHoras(Double.parseDouble(valor));
            entidadRepository.save(entidad);
        } catch (NumberFormatException e) {
            throw new BadRequestException("El valor de la meta debe ser un número válido: " + valor);
        }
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

    private SeguimientoEstudianteDTO mapToSeguimientoDTO(VistaSeguimientoEstudiante v, LocalDateTime ago, Set<UUID> validados) {
        double progreso = v.getHorasTotales() > 0 ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales() : 0;
        boolean alertaCritica = v.getUltimaActividad() == null || v.getUltimaActividad().isBefore(ago);
        boolean validado = validados.contains(v.getEstudianteId());

        return SeguimientoEstudianteDTO.builder()
                .estudianteId(v.getEstudianteId())
                .nombre(v.getNombreCompleto())
                .grado(v.getGrado())
                .entidadNombre(v.getEntidadNombre() != null ? v.getEntidadNombre() : "Sin Asignar")
                .horasValidadas(v.getHorasValidadas())
                .horasTotales(v.getHorasTotales())
                .porcentajeProgreso(progreso)
                .estado(v.getEstado())
                .alertaCritica(alertaCritica)
                .validado(validado)
                .ultimaActividad(v.getUltimaActividad())
                .build();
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
                .sorted((a, b) -> b.getActividad().getHoraInicio().compareTo(a.getActividad().getHoraInicio()))
                .limit(10)
                .map(ae -> new DetalleEstudianteDTO.BitacoraItem(
                        ae.getActividad().getHoraInicio().format(DateTimeFormatter.ISO_DATE),
                        ae.getActividad().getTitulo(),
                        ae.getHorasValidadas() != null ? ae.getHorasValidadas().doubleValue() : 0.0,
                        ae.getAsistencia() ? "Validado" : "Inasistencia"
                ))
                .toList();
    }

    private boolean matchesBusqueda(VistaSeguimientoEstudiante v, String busquedaLower, String busquedaOriginal) {
        return coincideNombre(v, busquedaLower) || coincideIdentificacion(v, busquedaOriginal);
    }

    private boolean coincideNombre(VistaSeguimientoEstudiante v, String busquedaLower) {
        return v.getNombreCompleto() != null && v.getNombreCompleto().toLowerCase().contains(busquedaLower);
    }

    private boolean coincideIdentificacion(VistaSeguimientoEstudiante v, String busqueda) {
        return v.getIdentificacion() != null && v.getIdentificacion().contains(busqueda);
    }

    private UUID getEntidadEduId(UUID coordinadorId) {
        Usuario usuario = usuarioRepository.findById(coordinadorId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado en base de datos"));
        if (usuario.getEntidadEducativa() == null) {
            throw new BadRequestException("El usuario no tiene una institución educativa asignada");
        }
        return usuario.getEntidadEducativa().getId();
    }
}
