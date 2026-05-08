package com.mgj.servicio_social.dto.auditoriaDTO;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditoriaResponseDTO(
        UUID id,
        UUID idUsuario,
        String tipoCambio,
        String cambio,
        LocalDateTime fecha
) {}
