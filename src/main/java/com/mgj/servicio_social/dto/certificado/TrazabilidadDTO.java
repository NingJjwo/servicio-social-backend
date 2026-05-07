package com.mgj.servicio_social.dto.certificado;

import java.time.LocalDateTime;
import java.util.UUID;

import com.mgj.servicio_social.model.ModeloGenerico;

public record TrazabilidadDTO(
        UUID id,
        String evento,
        LocalDateTime fechaEvento,
        String generadoPor,
        String archivoNombre
) implements ModeloGenerico {}
