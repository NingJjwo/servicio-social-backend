package com.mgj.servicio_social.dto.ofertaDTO;

import java.sql.Timestamp;

public record OfertaResponseDTO(
        String nombre,
        String nombreEntidad,
        String municipio,
        String departamento,
        String descripcion,
        Timestamp fechaInicio,
        Timestamp fechaFin,
        Integer cupos) {
}
