package com.mgj.servicio_social.dto.ofertaDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.sql.Timestamp;
import java.util.UUID;

public record OfertaResponseDTO(
                UUID id,
                String imageUrl,
                String nombre,
                UUID idEntidad,
                String nombreEntidad,
                String municipio,
                String departamento,
                String descripcion,
                Timestamp fechaInicio,
                Timestamp fechaFin,
                Integer cupos,
                String horario,
                String requisitos,
                String estado) implements ModeloGenerico {
}
