package com.mgj.servicio_social.dto.ActividadDTO;

import java.util.UUID;

public record ActividadEstudianteRequestDTO(
        UUID idActividad,
        UUID idEstudiante,
        String archivoEvidencia,
        String retroalimentacionEst) {
}
