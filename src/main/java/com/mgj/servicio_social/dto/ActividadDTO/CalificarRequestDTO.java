package com.mgj.servicio_social.dto.ActividadDTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CalificarRequestDTO(
        @NotNull(message = "La calificación es obligatoria")
        BigDecimal calificacion,

        @Size(max = 2000, message = "La observación no puede superar los 2000 caracteres")
        String observacion,

        @Size(max = 2000, message = "La retroalimentación no puede superar los 2000 caracteres")
        String retroalimentacionEnt) {
}
