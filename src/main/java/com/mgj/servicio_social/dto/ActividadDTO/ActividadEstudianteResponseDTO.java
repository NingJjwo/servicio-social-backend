package com.mgj.servicio_social.dto.ActividadDTO;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.ModeloGenerico;

import java.math.BigDecimal;
import java.util.UUID;

public record ActividadEstudianteResponseDTO(
        UUID id,
        UUID idActividad,
        UUID idEstudiante,
        Boolean asistencia,
        String observacion,
        String archivoEvidencia,
        String retroalimentacionEst,
        String retroalimentacionEnt,
        BigDecimal calificacion,
        BigDecimal valorHoras) implements ModeloGenerico {

    public static ActividadEstudianteResponseDTO from(ActividadEstudiante entity) {
        return new ActividadEstudianteResponseDTO(
                entity.getId(),
                entity.getActividad().getId(),
                entity.getEstudiante().getId(),
                entity.getAsistencia(),
                entity.getObservacion(),
                entity.getArchivoEvidencia(),
                entity.getRetroalimentacionEst(),
                entity.getRetroalimentacionEnt(),
                entity.getCalificacion(),
                entity.getActividad().getValorHoras());
    }
}
