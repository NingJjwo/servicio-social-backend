package com.mgj.servicio_social.dto.privacy;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ConsentimientoRequestDTO(
    @NotNull(message = "La política es obligatoria")
    UUID idPolitica,
    Boolean esMenor,
    String acudienteNombre
) {}
