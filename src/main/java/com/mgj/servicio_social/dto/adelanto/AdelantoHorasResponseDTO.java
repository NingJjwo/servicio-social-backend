package com.mgj.servicio_social.dto.adelanto;

import com.mgj.servicio_social.model.AdelantoHoras;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Usuario;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AdelantoHorasResponseDTO(
        UUID id,
        BigDecimal cantidadHoras,
        String actividadesRealizadas,
        String justificacion,
        LocalDateTime fechaRegistro,
        UUID idEstudiante,
        String nombreEstudiante,
        String identificacionEstudiante,
        UUID idRegistradoPor) implements ModeloGenerico {

    public static AdelantoHorasResponseDTO from(AdelantoHoras a) {
        Usuario est = a.getEstudiante();
        return new AdelantoHorasResponseDTO(
                a.getId(),
                a.getCantidadHoras(),
                a.getActividadesRealizadas(),
                a.getJustificacion(),
                a.getFechaRegistro(),
                est.getId(),
                est.getNombres() + " " + est.getApellidos(),
                est.getIdentificacion(),
                a.getRegistradoPor().getId());
    }
}
