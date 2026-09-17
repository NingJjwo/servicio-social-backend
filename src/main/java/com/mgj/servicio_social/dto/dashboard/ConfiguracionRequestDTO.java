package com.mgj.servicio_social.dto.dashboard;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record ConfiguracionRequestDTO(
        @JsonProperty("meta_horas")
        @NotBlank(message = "Falta el parámetro meta_horas en la configuración")
        String metaHoras
) {}
