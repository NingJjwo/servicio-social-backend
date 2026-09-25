package com.mgj.servicio_social.dto.anuncio;

import com.mgj.servicio_social.model.Anuncio;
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

    public static AnuncioResponse from(Anuncio a, boolean leido, long totalLecturas) {
        return new AnuncioResponse(
                a.getId(),
                a.getTitulo(),
                a.getContenido(),
                a.getFechaPublicacion(),
                a.getFechaExpiracion(),
                a.esUrgente(),
                a.getAudiencia() != null ? a.getAudiencia() : Audiencia.TODOS,
                a.esArchivado(),
                leido,
                totalLecturas);
    }
}
