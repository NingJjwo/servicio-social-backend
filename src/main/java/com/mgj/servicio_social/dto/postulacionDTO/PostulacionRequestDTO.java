package com.mgj.servicio_social.dto.postulacionDTO;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PostulacionRequestDTO(
        @NotNull(message = "El estudiante es obligatorio")
        UUID idEstudiante,
        @NotNull(message = "La oferta es obligatoria")
        UUID idOfertaEntSs) {
}
