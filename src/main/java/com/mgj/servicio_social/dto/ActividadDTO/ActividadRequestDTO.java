package com.mgj.servicio_social.dto.ActividadDTO;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ActividadRequestDTO(
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 100, message = "El título no puede superar los 100 caracteres")
        String titulo,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
        String descripcion,

        @NotBlank(message = "El tipo de actividad es obligatorio")
        @Size(max = 50, message = "El tipo de actividad no puede superar los 50 caracteres")
        String tipo,

        @NotNull(message = "El valor de horas es obligatorio")
        BigDecimal valorHoras,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalDateTime horaInicio,

        @NotNull(message = "La hora de fin es obligatoria")
        LocalDateTime horaFin,

        @NotNull(message = "La oferta de la entidad es obligatoria")
        @JsonAlias({"idOfertaEntidad", "idOfertaEntSs", "ofertaEntidadId"})
        UUID ofertaEntidad
) {
}
