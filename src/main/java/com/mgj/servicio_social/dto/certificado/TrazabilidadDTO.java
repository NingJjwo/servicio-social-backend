package com.mgj.servicio_social.dto.certificado;

import com.mgj.servicio_social.model.ModeloGenerico;

import java.time.LocalDateTime;
import java.util.UUID;

public record TrazabilidadDTO(
        UUID id,
        String evento,
        LocalDateTime fechaEvento,
        String generadoPor,
        String archivoNombre
) implements ModeloGenerico {}
