package com.mgj.servicio_social.dto.postulacionDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.sql.Timestamp;
import java.util.UUID;

public record PostulacionResponseDTO(
                UUID id,
                UUID idEstudiante,
                UUID idOfertaEntSs,
                String nombreOferta,
                Boolean estado,
                Timestamp fechaAceptado,
                Boolean rechazado) implements ModeloGenerico {
}
