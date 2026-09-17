package com.mgj.servicio_social.dto.asistencia;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record AsistenciaBulkRequest(
        @NotNull(message = "El ID de la actividad es obligatorio")
        UUID idActividad,

        @NotEmpty(message = "Debe seleccionar al menos un estudiante")
        List<UUID> idEstudiantes,

        @NotNull(message = "El estado de asistencia es obligatorio")
        Boolean asistencia) {
}
