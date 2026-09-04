package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.util.List;

public record DashboardEntidadDTO(
        long totalActividadesPorAprobar,
        long totalEstudiantesEnCurso,
        long totalEstudiantesFinalizados,
        long totalPostulacionesPendientes,
        List<ResumenColegioDTO> resumenPorColegio
) implements ModeloGenerico {}
