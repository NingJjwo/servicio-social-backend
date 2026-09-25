package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionPayload;
import com.mgj.servicio_social.dto.evaluacion.EvaluacionResumenDTO;
import com.mgj.servicio_social.dto.evaluacion.ReporteAnonimoDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ConflictException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.EvaluacionRetroalimentacion;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.enums.EstadoPostulacion;
import com.mgj.servicio_social.model.enums.TipoEvaluador;
import com.mgj.servicio_social.repository.EvaluacionRetroalimentacionRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EvaluacionService {

    private final EvaluacionRetroalimentacionRepository evaluacionRepository;
    private final PostulacionEstudianteRepository postulacionRepository;
    private final FiltroComentarioService filtroComentario;

    private final Map<TipoEvaluador, EvaluacionMapper> mappers;

    public EvaluacionService(
            EvaluacionRetroalimentacionRepository evaluacionRepository,
            PostulacionEstudianteRepository postulacionRepository,
            FiltroComentarioService filtroComentario,
            List<EvaluacionMapper> mapperList) {

        this.evaluacionRepository = evaluacionRepository;
        this.postulacionRepository = postulacionRepository;
        this.filtroComentario = filtroComentario;
        this.mappers = mapperList.stream()
                .collect(Collectors.toMap(EvaluacionMapper::tipo, Function.identity()));
    }

    @Transactional
    public EvaluacionResumenDTO registrarEvaluacion(UUID postulacionId, EvaluacionPayload payload) {
        PostulacionEstudiante postulacion = resolvePostulacion(postulacionId);

        TipoEvaluador tipo = payload.getTipo();
        validarEvaluacionNueva(postulacion, tipo);

        filtroComentario.validar(payload.getComentario());

        EvaluacionRetroalimentacion entidad = resolveMapper(tipo).toEntity(postulacionId, payload);
        EvaluacionRetroalimentacion guardada = evaluacionRepository.save(entidad);

        log.info("[Evaluacion] Evaluación registrada: postulacion={} tipo={} id={}",
                postulacionId, tipo, guardada.getId());

        return toResumen(guardada);
    }

    @Transactional(readOnly = true)
    public List<EvaluacionResumenDTO> getEvaluacionesPorPostulacion(UUID postulacionId) {
        if (!postulacionRepository.existsById(postulacionId)) {
            throw new ResourceNotFoundException("Postulación no encontrada: " + postulacionId);
        }
        return evaluacionRepository.findByPostulacionId(postulacionId)
                .stream()
                .map(this::toResumen)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReporteAnonimoDTO getReporteAnonimo() {
        ReporteAnonimoDTO reporte = new ReporteAnonimoDTO(
                evaluacionRepository.countByTipo(TipoEvaluador.ESTUDIANTE),
                round(evaluacionRepository.avgCriterio1(TipoEvaluador.ESTUDIANTE)),
                round(evaluacionRepository.avgCriterio2(TipoEvaluador.ESTUDIANTE)),
                round(evaluacionRepository.avgCriterio3(TipoEvaluador.ESTUDIANTE)),

                evaluacionRepository.countByTipo(TipoEvaluador.ENTIDAD),
                round(evaluacionRepository.avgCriterio1(TipoEvaluador.ENTIDAD)),
                round(evaluacionRepository.avgCriterio2(TipoEvaluador.ENTIDAD)),
                round(evaluacionRepository.avgCriterio3(TipoEvaluador.ENTIDAD))
        );

        log.info("[Evaluacion] Reporte anónimo generado: evalEst={} evalEnt={}",
                reporte.totalEvaluacionesEstudiante(), reporte.totalEvaluacionesEntidad());

        return reporte;
    }

    private PostulacionEstudiante resolvePostulacion(UUID postulacionId) {
        return postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Postulación no encontrada: " + postulacionId));
    }

    private void validarEvaluacionNueva(PostulacionEstudiante postulacion, TipoEvaluador tipo) {
        if (postulacion.esRechazada()) {
            throw new BadRequestException(
                    "La postulación fue rechazada; no es posible registrar una evaluación.");
        }
        if (evaluacionRepository.existsByPostulacionIdAndTipoEvaluador(postulacion.getId(), tipo)) {
            throw new ConflictException(
                    "Ya existe una evaluación de tipo " + tipo + " para esta postulación.");
        }
    }

    private EvaluacionMapper resolveMapper(TipoEvaluador tipo) {
        EvaluacionMapper mapper = mappers.get(tipo);
        if (mapper == null) {
            throw new BadRequestException("Tipo de evaluador no soportado: " + tipo);
        }
        return mapper;
    }

    private EvaluacionResumenDTO toResumen(EvaluacionRetroalimentacion evaluacion) {
        return new EvaluacionResumenDTO(
                evaluacion.getId(),
                evaluacion.getTipoEvaluador().name(),
                evaluacion.getCriterio1(),
                evaluacion.getCriterio2(),
                evaluacion.getCriterio3(),
                evaluacion.getComentario(),
                evaluacion.getFechaRegistro()
        );
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}