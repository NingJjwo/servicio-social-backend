package com.mgj.servicio_social.dto.anuncio;

import com.mgj.servicio_social.model.enums.Audiencia;
import java.time.LocalDateTime;
import java.util.UUID;

public record AnuncioResponse(
        UUID id,
        String titulo,
        String contenido,
        LocalDateTime fechaPublicacion,
        LocalDateTime fechaExpiracion,
        boolean urgente,
        Audiencia audiencia,
        boolean archivado,
        boolean leido,
        long totalLecturas) {
}
