package com.mgj.servicio_social.dto.dashboard;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ConfiguracionRequestDTO(
        @JsonProperty("meta_horas")
        @NotNull(message = "Falta el parámetro meta_horas en la configuración")
        @PositiveOrZero(message = "La meta de horas no puede ser negativa")
        BigDecimal metaHoras
) {}
