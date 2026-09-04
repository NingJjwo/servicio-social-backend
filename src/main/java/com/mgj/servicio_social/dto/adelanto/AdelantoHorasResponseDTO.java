package com.mgj.servicio_social.dto.adelanto;

import com.mgj.servicio_social.model.ModeloGenerico;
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
        UUID idRegistradoPor
) implements ModeloGenerico {
}
