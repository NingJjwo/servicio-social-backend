package com.mgj.servicio_social.dto.ActividadDTO;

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
        BigDecimal valorHoras) {
}
