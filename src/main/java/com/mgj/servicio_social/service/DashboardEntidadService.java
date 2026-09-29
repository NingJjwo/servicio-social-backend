package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.dashboard.DashboardEntidadDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenColegioDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.EstadoPostulacion;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.util.TokenPrincipalExtractor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private final CurrentUserService currentUserService;
    private final TokenPrincipalExtractor tokenPrincipalExtractor;

    private final OfertaEntidadRepository ofertaEntidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;

    @Transactional(readOnly = true)
    public DashboardEntidadDTO getResumen(UUID entidadId, JwtAuthenticationToken token) {
        UUID idEntidad = resolverEntidadPermitida(entidadId, token);

        List<OfertaEntidad> ofertas = resolverOfertas(idEntidad);
        if (ofertas.isEmpty()) {
            return resumenVacio();
        }

        return construirResumen(ofertas, idEntidad);
    }

    private UUID resolverEntidadPermitida(UUID entidadId, JwtAuthenticationToken token) {
        if (tokenPrincipalExtractor.isAdmin(token) && entidadId != null) {
            return entidadId;
        }
        UUID entidadDelCaller = currentUserService.resolveEntidadReceptoraId(token).orElse(null);
        if (entidadId == null) {
            if (entidadDelCaller == null) {
                throw new BadRequestException("No se pudo identificar la entidad receptora.");
            }
            return entidadDelCaller;
        }
        if (!entidadId.equals(entidadDelCaller)) {
            throw new ResourceNotFoundException("Entidad no encontrada con ID: " + entidadId);
        }
        return entidadId;
    }

    private DashboardEntidadDTO construirResumen(List<OfertaEntidad> ofertas, UUID entidadId) {
        List<PostulacionEstudiante> todasPostulaciones = postulacionRepository
                .findByOfertaEntidadIdIn(resolverOfertaIds(ofertas));

        long postulacionesPendientes = todasPostulaciones.stream()
                .filter(PostulacionEstudiante::esPendiente)
                .count();

        List<PostulacionEstudiante> postulacionesAceptadas = todasPostulaciones.stream()
                .filter(PostulacionEstudiante::esAceptadaOFinalizada)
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

        for (PostulacionEstudiante postulacion : postulacionesAceptadas) {
            Usuario estudiante = postulacion.getEstudiante();
            if (estudiante == null) continue;
            estudianteIds.add(estudiante.getId());
            if (estudiante.getEntidadEducativa() != null) {
                UUID colegioId = estudiante.getEntidadEducativa().getId();
                porColegio.computeIfAbsent(colegioId, k -> new ArrayList<>()).add(postulacion);
                nombresColegio.put(colegioId, estudiante.getEntidadEducativa().getNombre());
            } else {
                UUID defaultId = UUID.fromString("00000000-0000-0000-0000-000000000000");
                porColegio.computeIfAbsent(defaultId, k -> new ArrayList<>()).add(postulacion);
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
                .filter(actividadEstudiante -> actividadEstudiante.perteneceAEntidad(entidadId))
                .collect(Collectors.groupingBy(actividadEstudiante -> actividadEstudiante.getEstudiante().getId()));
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
                .map(postulacion -> resumenEstudiante(postulacion, actividadesPorEstudiante))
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
            PostulacionEstudiante postulacion,
            Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante
    ) {
        List<ActividadEstudiante> actsEntidad = actividadesPorEstudiante
                .getOrDefault(postulacion.getEstudiante().getId(), List.of());

        int pendientes = (int) actsEntidad.stream()
                .filter(ActividadEstudiante::estaPendienteAprobacion)
                .count();

        double horasValidadas = sumarHorasValidadas(actsEntidad);

        return new EstudianteResumen(
                pendientes,
                horasValidadas,
                isFinalizado(horasValidadas, postulacion)
        );
    }

    private double sumarHorasValidadas(List<ActividadEstudiante> actsEntidad) {
        return actsEntidad.stream()
                .filter(ActividadEstudiante::esValidada)
                .mapToDouble(actividadEstudiante -> actividadEstudiante.getActividad().getValorHoras() != null
                        ? actividadEstudiante.getActividad().getValorHoras().doubleValue() : 0.0)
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
                .mapToLong(colegio -> colegio.totalEstudiantes() - colegio.estudiantesFinalizados())
                .sum();

        return new TotalesEntidad(actividadesPorAprobar, estudiantesEnCurso, estudiantesFinalizados);
    }

    private boolean isFinalizado(double horasValidadas, PostulacionEstudiante postulacion) {
        return horasValidadas >= 80.0 || postulacion.esFinalizada();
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