package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.dashboard.DashboardEntidadDTO;
import com.mgj.servicio_social.dto.dashboard.ResumenColegioDTO;
import com.mgj.servicio_social.model.*;
import com.mgj.servicio_social.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.*;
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
            return new DashboardEntidadDTO(0, 0, 0, 0, List.of());
        }

        List<OfertaEntidad> ofertas = ofertaEntidadRepository.findByEntidad_Id(entidadId);
        if (ofertas.isEmpty()) {
            return new DashboardEntidadDTO(0, 0, 0, 0, List.of());
        }

        Set<UUID> ofertaIds = ofertas.stream().map(OfertaEntidad::getId).collect(Collectors.toSet());
        List<PostulacionEstudiante> todasPostulaciones = postulacionRepository.findByOfertaEntidadIdIn(ofertaIds);

        long postulacionesPendientes = todasPostulaciones.stream()
                .filter(this::isPendiente)
                .count();

        List<PostulacionEstudiante> postulacionesAceptadas = todasPostulaciones.stream()
                .filter(this::isAceptada)
                .toList();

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

        Map<UUID, List<ActividadEstudiante>> actividadesPorEstudiante = estudianteIds.isEmpty()
                ? Map.of()
                : actividadEstudianteRepository.findByEstudiante_IdIn(estudianteIds).stream()
                        .filter(a -> perteneceAEntidad(a, entidadId))
                        .collect(Collectors.groupingBy(a -> a.getEstudiante().getId()));

        long totalActividadesPorAprobar = 0;
        long totalEstudiantesEnCurso = 0;
        long totalEstudiantesFinalizados = 0;
        List<ResumenColegioDTO> resumenColegios = new ArrayList<>();

        for (Map.Entry<UUID, List<PostulacionEstudiante>> entry : porColegio.entrySet()) {
            UUID colegioId = entry.getKey();
            List<PostulacionEstudiante> posts = entry.getValue();
            String nombreColegio = nombresColegio.getOrDefault(colegioId, "Colegio");

            int cantEstudiantes = posts.size();
            int actsPendientesColegio = 0;
            int finalizadosColegio = 0;
            double sumaHorasColegio = 0.0;

            for (PostulacionEstudiante p : posts) {
                Usuario est = p.getEstudiante();
                if (est == null) continue;

                List<ActividadEstudiante> actsEntidad = actividadesPorEstudiante.getOrDefault(est.getId(), List.of());

                long pend = actsEntidad.stream()
                        .filter(a -> Boolean.FALSE.equals(a.getAsistencia()) && a.getArchivoEvidencia() != null)
                        .count();

                actsPendientesColegio += pend;
                totalActividadesPorAprobar += pend;

                double horasVal = actsEntidad.stream()
                        .filter(a -> Boolean.TRUE.equals(a.getAsistencia()))
                        .mapToDouble(a -> a.getActividad().getValorHoras() != null ? a.getActividad().getValorHoras().doubleValue() : 0.0)
                        .sum();

                sumaHorasColegio += horasVal;

                if (isFinalizado(horasVal, p.getEstado(), p.getFechaAceptado())) {
                    finalizadosColegio++;
                    totalEstudiantesFinalizados++;
                } else {
                    totalEstudiantesEnCurso++;
                }
            }

            double promedioHoras = cantEstudiantes > 0 ? Math.round((sumaHorasColegio / cantEstudiantes) * 10.0) / 10.0 : 0.0;
            double porcentajeProgreso = Math.min(100.0, Math.round((promedioHoras / 80.0 * 100.0) * 10.0) / 10.0);

            resumenColegios.add(new ResumenColegioDTO(
                    colegioId,
                    nombreColegio,
                    cantEstudiantes,
                    actsPendientesColegio,
                    finalizadosColegio,
                    promedioHoras,
                    porcentajeProgreso
            ));
        }

        resumenColegios.sort((a, b) -> Integer.compare(b.actividadesPendientes(), a.actividadesPendientes()));

        return new DashboardEntidadDTO(
                totalActividadesPorAprobar,
                totalEstudiantesEnCurso,
                totalEstudiantesFinalizados,
                postulacionesPendientes,
                resumenColegios
        );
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
}
