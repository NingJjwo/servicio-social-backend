package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;

import java.time.LocalDateTime;
import java.util.UUID;

public record SeguimientoEstudianteDTO(
        UUID estudianteId,
        String nombre,
        String grado,
        String entidadNombre,
        Double horasValidadas,
        Double horasTotales,
        Double porcentajeProgreso,
        String estado,
        Boolean alertaCritica,
        Boolean validado,
        LocalDateTime ultimaActividad
) implements ModeloGenerico {
}
