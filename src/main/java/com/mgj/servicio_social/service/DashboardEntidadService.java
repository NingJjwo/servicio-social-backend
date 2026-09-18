package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.dashboard.DashboardEntidadDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenColegioDTO;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardEntidadService {

    private final OfertaEntidadRepository ofertaEntidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;

    @Transactional(readOnly = true)
    public DashboardEntidadDTO getResumen(UUID entidadId) {
        if (entidadId == null) {
            return resumenVacio();
        }

        List<OfertaEntidad> ofertas = resolverOfertas(entidadId);
        if (ofertas.isEmpty()) {
            return resumenVacio();
        }

        return construirResumen(ofertas, entidadId);
    }

    private DashboardEntidadDTO construirResumen(List<OfertaEntidad> ofertas, UUID entidadId) {
        List<PostulacionEstudiante> todasPostulaciones = postulacionRepository
                .findByOfertaEntidadIdIn(resolverOfertaIds(ofertas));

        long postulacionesPendientes = todasPostulaciones.stream()
                .filter(this::isPendiente)
                .count();

        List<PostulacionEstudiante> postulacionesAceptadas = todasPostulaciones.stream()
                .filter(this::isAceptada)
                .toList();

        AgrupacionColegios agrupacion = agruparPorColegio(postulacionesAceptadas);
        Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante = cargarActividades(agrupacion, entidadId);

        List<ResumenColegioDTO> resumenColegios = construirResumenColegios(agrupacion, actividadesPorEstudiante);
        TotalesEntidad totales = sumarTotales(resumenColegios);

        return new DashboardEntidadDTO(
                totales.actividadesPorAprobar(),
                totales.estudiantesEnCurso(),
                totales.estudiantesFinalizados(),
                postulacionesPendientes,
                resumenColegios
        );
    }

    private DashboardEntidadDTO resumenVacio() {
        return new DashboardEntidadDTO(0, 0, 0, 0, List.of());
    }

    private List<OfertaEntidad> resolverOfertas(UUID entidadId) {
        return ofertaEntidadRepository.findByEntidad_Id(entidadId);
    }

    private Set<UUID> resolverOfertaIds(List<OfertaEntidad> ofertas) {
        return ofertas.stream().map(OfertaEntidad::getId).collect(Collectors.toSet());
    }

    private AgrupacionColegios agruparPorColegio(List<PostulacionEstudiante> postulacionesAceptadas) {
        Map<UUID, List<PostulacionEstudiante>> porColegio = new HashMap<>();
        Map<UUID, String> nombresColegio = new HashMap<>();
        Set<UUID> estudianteIds = new HashSet<>();

        for (PostulacionEstudiante p : postulacionesAceptadas) {
            Usuario est = p.getEstudiante();
            if (est == null) continue;
            estudianteIds.add(est.getId());
            if (est.getEntidadEducativa() != null) {
                UUID colegioId = est.getEntidadEducativa().getId();
                porColegio.computeIfAbsent(colegioId, k -> new ArrayList<>()).add(p);
                nombresColegio.put(colegioId, est.getEntidadEducativa().getNombre());
            } else {
                UUID defaultId = UUID.fromString("00000000-0000-0000-0000-000000000000");
                porColegio.computeIfAbsent(defaultId, k -> new ArrayList<>()).add(p);
                nombresColegio.putIfAbsent(defaultId, "Institución no especificada");
            }
        }

        return new AgrupacionColegios(porColegio, nombresColegio, estudianteIds);
    }

    private Map<UUID, List<ActividadEstudiante>> cargarActividades(AgrupacionColegios agrupacion, UUID entidadId) {
        if (agrupacion.estudianteIds().isEmpty()) {
            return Map.of();
        }
        return actividadEstudianteRepository.findByEstudiante_IdIn(agrupacion.estudianteIds()).stream()
                .filter(a -> perteneceAEntidad(a, entidadId))
                .collect(Collectors.groupingBy(a -> a.getEstudiante().getId()));
    }

    private List<ResumenColegioDTO> construirResumenColegios(
            AgrupacionColegios agrupacion,
            Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante
    ) {
        return agrupacion.porColegio().entrySet().stream()
                .map(entry -> construirResumenColegio(entry.getKey(), entry.getValue(),
                        agrupacion.nombresColegio(), actividadesPorEstudiante))
                .sorted(Comparator.comparingInt(ResumenColegioDTO::actividadesPendientes).reversed())
                .toList();
    }

    private ResumenColegioDTO construirResumenColegio(
            UUID colegioId,
            List<PostulacionEstudiante> posts,
            Map<UUID, String> nombresColegio,
            Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante
    ) {
        String nombreColegio = nombresColegio.getOrDefault(colegioId, "Colegio");
        int cantEstudiantes = posts.size();

        List<EstudianteResumen> resumenes = posts.stream()
                .map(p -> resumenEstudiante(p, actividadesPorEstudiante))
                .toList();

        int actsPendientesColegio = resumenes.stream()
                .mapToInt(EstudianteResumen::actividadesPendientes)
                .sum();

        int finalizadosColegio = (int) resumenes.stream()
                .filter(EstudianteResumen::finalizado)
                .count();

        double promedioHoras = promedioHorasColegio(resumenes, cantEstudiantes);
        double porcentajeProgreso = porcentajeProgreso(promedioHoras);

        return new ResumenColegioDTO(
                colegioId,
                nombreColegio,
                cantEstudiantes,
                actsPendientesColegio,
                finalizadosColegio,
                promedioHoras,
                porcentajeProgreso
        );
    }

    private EstudianteResumen resumenEstudiante(
            PostulacionEstudiante p,
            Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante
    ) {
        List<ActividadEstudiante> actsEntidad = actividadesPorEstudiante
                .getOrDefault(p.getEstudiante().getId(), List.of());

        int pendientes = (int) actsEntidad.stream()
                .filter(a -> Boolean.FALSE.equals(a.getAsistencia()) && a.getArchivoEvidencia() != null)
                .count();

        double horasValidadas = sumarHorasValidadas(actsEntidad);

        return new EstudianteResumen(
                pendientes,
                horasValidadas,
                isFinalizado(horasValidadas, p.getEstado(), p.getFechaAceptado())
        );
    }

    private double sumarHorasValidadas(List<ActividadEstudiante> actsEntidad) {
        return actsEntidad.stream()
                .filter(a -> Boolean.TRUE.equals(a.getAsistencia()))
                .mapToDouble(a -> a.getActividad().getValorHoras() != null
                        ? a.getActividad().getValorHoras().doubleValue() : 0.0)
                .sum();
    }

    private double promedioHorasTotales(List<EstudianteResumen> resumenes, int cantEstudiantes) {
        double sumaHoras = resumenes.stream()
                .mapToDouble(EstudianteResumen::horasValidadas)
                .sum();
        return sumaHoras / cantEstudiantes;
    }

    private double promedioHorasColegio(List<EstudianteResumen> resumenes, int cantEstudiantes) {
        if (cantEstudiantes == 0) {
            return 0.0;
        }
        return Math.round(promedioHorasTotales(resumenes, cantEstudiantes) * 10.0) / 10.0;
    }

    private double porcentajeProgreso(double promedioHoras) {
        return Math.min(100.0, Math.round((promedioHoras / 80.0 * 100.0) * 10.0) / 10.0);
    }

    private TotalesEntidad sumarTotales(List<ResumenColegioDTO> resumenColegios) {
        long actividadesPorAprobar = resumenColegios.stream()
                .mapToLong(ResumenColegioDTO::actividadesPendientes)
                .sum();

        long estudiantesFinalizados = resumenColegios.stream()
                .mapToLong(ResumenColegioDTO::estudiantesFinalizados)
                .sum();

        long estudiantesEnCurso = resumenColegios.stream()
                .mapToLong(c -> c.totalEstudiantes() - c.estudiantesFinalizados())
                .sum();

        return new TotalesEntidad(actividadesPorAprobar, estudiantesEnCurso, estudiantesFinalizados);
    }

    private boolean isFinalizado(double horasValidadas, Boolean estado, Timestamp fechaAceptado) {
        return horasValidadas >= 80.0 || (Boolean.FALSE.equals(estado) && fechaAceptado != null);
    }

    private boolean isPendiente(PostulacionEstudiante p) {
        return Boolean.FALSE.equals(p.getEstado()) && Boolean.FALSE.equals(p.getRechazado()) && p.getFechaAceptado() == null;
    }

    private boolean isAceptada(PostulacionEstudiante p) {
        return Boolean.TRUE.equals(p.getEstado()) || (p.getFechaAceptado() != null && !Boolean.TRUE.equals(p.getRechazado()));
    }

    private boolean perteneceAEntidad(ActividadEstudiante a, UUID entidadId) {
        return a.getActividad() != null && a.getActividad().getOfertaEntidad() != null
                && a.getActividad().getOfertaEntidad().getEntidad() != null
                && entidadId.equals(a.getActividad().getOfertaEntidad().getEntidad().getId());
    }

    private record AgrupacionColegios(
            Map<UUID, List<PostulacionEstudiante>> porColegio,
            Map<UUID, String> nombresColegio,
            Set<UUID> estudianteIds
    ) {
    }

    private record EstudianteResumen(
            int actividadesPendientes,
            double horasValidadas,
            boolean finalizado
    ) {
    }

    private record TotalesEntidad(
            long actividadesPorAprobar,
            long estudiantesEnCurso,
            long estudiantesFinalizados
    ) {
    }
}