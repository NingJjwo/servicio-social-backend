package com.mgj.servicio_social.dto.auditoriaDTO;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditoriaFilterDTO(
        String tipoCambio,
        UUID idUsuario,
        LocalDateTime fechaDesde,
        LocalDateTime fechaHasta
) {}
