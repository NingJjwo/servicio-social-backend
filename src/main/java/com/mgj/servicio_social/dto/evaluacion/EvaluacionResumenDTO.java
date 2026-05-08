package com.mgj.servicio_social.dto.evaluacion;

import java.time.LocalDateTime;
import java.util.UUID;

public record EvaluacionResumenDTO(
    UUID id,
    String tipoEvaluador,
    int criterio1,
    int criterio2,
    int criterio3,
    String comentario,
    LocalDateTime fechaRegistro
) {}
