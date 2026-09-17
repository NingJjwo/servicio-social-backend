package com.mgj.servicio_social.dto.adelanto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record AdelantoHorasRequestDTO(
        @NotNull(message = "El identificador del estudiante es obligatorio")
        UUID idEstudiante,

        @NotNull(message = "La cantidad de horas es obligatoria")
        @DecimalMin(value = "0.01", message = "La cantidad de horas debe ser mayor a 0")
        BigDecimal cantidadHoras,

        @NotBlank(message = "Las actividades realizadas son obligatorias")
        String actividadesRealizadas,

        @NotBlank(message = "La justificación es obligatoria")
        String justificacion
) {}
