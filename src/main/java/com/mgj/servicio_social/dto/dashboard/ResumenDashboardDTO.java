package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.Builder;

@Builder
public record ResumenDashboardDTO(
        long totalEstudiantes,
        long completados,
        long enProceso,
        long sinIniciar,
        double porcentajeCumplimientoGlobal) implements ModeloGenerico {
}
