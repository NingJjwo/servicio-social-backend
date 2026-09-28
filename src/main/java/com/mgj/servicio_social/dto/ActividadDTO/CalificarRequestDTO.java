package com.mgj.servicio_social.dto.ActividadDTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CalificarRequestDTO(
        @NotNull(message = "La calificación es obligatoria")
        @DecimalMin(value = "0", message = "La calificación no puede ser negativa")
        @DecimalMax(value = "5", message = "La calificación máxima es 5")
        BigDecimal calificacion,

        @Size(max = 2000, message = "La observación no puede superar los 2000 caracteres")
        String observacion,

        @Size(max = 2000, message = "La retroalimentación no puede superar los 2000 caracteres")
        String retroalimentacionEnt) {
}
