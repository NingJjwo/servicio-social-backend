package com.mgj.servicio_social.dto.ActividadDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.util.UUID;
import java.math.BigDecimal;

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
}
