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
import com.mgj.servicio_social.repository.ConfiguracionRepository;
import com.mgj.servicio_social.repository.DashboardRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final String META_CLAVE = "META_HORAS_SS";
    private static final String[] NOMBRES_MESES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private final DashboardExcelExporter dashboardExcelExporter;
    private final DashboardPdfExporter dashboardPdfExporter;

    private final DashboardRepository dashboardRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final EntidadRepository entidadRepository;
    private final CertificadoTrazabilidadRepository certificadoTrazabilidadRepository;

    @Transactional(readOnly = true)
    public ResumenDashboardDTO getResumen(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        List<Object[]> counts = dashboardRepository.countByEstado(idEntEdu, coordinadorId);
        long total = 0;
        long completados = 0;
        long enProceso = 0;
        long sinIniciar = 0;

        for (Object[] row : counts) {
            String estado = (String) row[0];
            long count = (long) row[1];
            total += count;
            if ("Finalizado".equals(estado)) {
                completados = count;
            } else if ("En proceso".equals(estado)) {
                enProceso = count;
            } else if ("Iniciado".equals(estado)) {
                sinIniciar = count;
            }
        }

        double cumplimiento = total > 0 ? Math.round(((double) completados / total * 100.0) * 100.0) / 100.0 : 0;

        return ResumenDashboardDTO.builder()
                .totalEstudiantes(total)
                .completados(completados)
                .enProceso(enProceso)
                .sinIniciar(sinIniciar)
                .porcentajeCumplimientoGlobal(cumplimiento)
                .build();
    }

    @Transactional(readOnly = true)
    public List<SeguimientoEstudianteDTO> getSeguimiento(UUID coordinadorId, String grado, String busqueda) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        final String fGrado = (grado != null && grado.trim().isEmpty()) ? null : grado;
        final String fBusqueda = (busqueda != null && busqueda.trim().isEmpty()) ? null : busqueda;

        LocalDateTime ago = LocalDateTime.now().minusMonths(1);

        return dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(coordinadorId))
                .filter(v -> fGrado == null || fGrado.equalsIgnoreCase(v.getGrado()))
                .filter(v -> fBusqueda == null ||
                             (v.getNombreCompleto() != null && v.getNombreCompleto().toLowerCase().contains(fBusqueda.toLowerCase())) ||
                             (v.getIdentificacion() != null && v.getIdentificacion().contains(fBusqueda)))
                .map(v -> SeguimientoEstudianteDTO.builder()
                        .estudianteId(v.getEstudianteId())
                        .nombre(v.getNombreCompleto())
                        .grado(v.getGrado())
                        .entidadNombre(v.getEntidadNombre() != null ? v.getEntidadNombre() : "Sin Asignar")
                        .horasValidadas(v.getHorasValidadas())
                        .horasTotales(v.getHorasTotales())
                        .porcentajeProgreso(v.getHorasTotales() > 0 ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales() : 0)
                        .estado(v.getEstado())
                        .alertaCritica(v.getUltimaActividad() == null || v.getUltimaActividad().isBefore(ago))
                        .validado(certificadoTrazabilidadRepository
                                .existsByEstudianteIdAndEvento(v.getEstudianteId(), "VALIDADO_INSTITUCION"))
                        .ultimaActividad(v.getUltimaActividad())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public EstadisticasDashboardDTO getEstadisticas(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        List<EstadisticasDashboardDTO.EvolucionMensual> evolucion = dashboardRepository.getEvolucionMensual(idEntEdu).stream()
                .map(row -> {
                    int mesNum = ((Number) row[0]).intValue();
                    String mesNombre = (mesNum >= 1 && mesNum <= 12) ? NOMBRES_MESES[mesNum - 1] : "Mes " + mesNum;
                    return new EstadisticasDashboardDTO.EvolucionMensual(mesNombre, ((Number) row[1]).doubleValue());
                })
                .toList();

        List<Object[]> cumplimientoGrado = dashboardRepository.getPromedioCumplimientoPorGrado(idEntEdu);
        List<EstadisticasDashboardDTO.CumplimientoPorGrado> cumplimiento = cumplimientoGrado.stream()
                .map(row -> new EstadisticasDashboardDTO.CumplimientoPorGrado((String) row[0], ((Double) row[1]).intValue()))
                .toList();

        List<EstadisticasDashboardDTO.TopEntidad> top = dashboardRepository.getTopEntidades(idEntEdu).stream()
                .map(row -> new EstadisticasDashboardDTO.TopEntidad(
                        (String) row[0],
                        ((Number) row[1]).doubleValue(),
                        ((Number) row[2]).longValue()
                ))
                .toList();

        return EstadisticasDashboardDTO.builder()
                .evolucionMensual(evolucion)
                .cumplimientoPorGrado(cumplimiento)
                .topEntidades(top)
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

        List<DetalleEstudianteDTO.BitacoraItem> bitacora = activities.stream()
                .sorted((a, b) -> b.getActividad().getHoraInicio().compareTo(a.getActividad().getHoraInicio()))
                .limit(10)
                .map(ae -> new DetalleEstudianteDTO.BitacoraItem(
                        ae.getActividad().getHoraInicio().format(DateTimeFormatter.ISO_DATE),
                        ae.getActividad().getTitulo(),
                        ae.getHorasValidadas() != null ? ae.getHorasValidadas().doubleValue() : 0.0,
                        ae.getAsistencia() ? "Validado" : "Inasistencia"
                ))
                .toList();

        return DetalleEstudianteDTO.builder()
                .perfil(perfil)
                .entidad(entidad)
                .bitacoraReciente(bitacora)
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
        List<VistaSeguimientoEstudiante> data = dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(coordinadorId))
                .toList();
        return dashboardExcelExporter.export(data);
    }

    @Transactional(readOnly = true)
    public byte[] exportPdf(UUID coordinadorId) {
        UUID idEntEdu = getEntidadEduId(coordinadorId);
        List<VistaSeguimientoEstudiante> data = dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(coordinadorId))
                .toList();
        return dashboardPdfExporter.export(data);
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
