package com.mgj.servicio_social.dto.evaluacion;

public record ReporteAnonimoDTO(
    long   totalEvaluacionesEstudiante,
    double promedioAcompaniamiento,
    double promedioAprendizaje,
    double promedioLogistica,

    long   totalEvaluacionesEntidad,
    double promedioCompromiso,
    double promedioPuntualidad,
    double promedioDesempenio
) {}
