package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.util.UUID;

public record ResumenColegioDTO(
        UUID idColegio,
        String nombreColegio,
        int totalEstudiantes,
        int actividadesPendientes,
        int estudiantesFinalizados,
        double promedioHoras,
        double porcentajeProgreso
) implements ModeloGenerico {}
