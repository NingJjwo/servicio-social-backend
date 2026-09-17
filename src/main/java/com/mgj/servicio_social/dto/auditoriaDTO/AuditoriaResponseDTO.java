package com.mgj.servicio_social.dto.auditoriaDTO;

import com.mgj.servicio_social.model.Auditoria;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditoriaResponseDTO(
        UUID id,
        UUID idUsuario,
        String tipoCambio,
        String cambio,
        LocalDateTime fecha
) {

    public static AuditoriaResponseDTO from(Auditoria a) {
        return new AuditoriaResponseDTO(
                a.getId(),
                a.getIdUsuario(),
                a.getTipoCambio(),
                a.getCambio(),
                a.getFecha()
        );
    }
}
