package com.mgj.servicio_social.dto.postulacionDTO;

import java.sql.Timestamp;
import java.util.UUID;

public record PostulacionRequestDTO(
                UUID idEstudiante,
                UUID idOfertaEntSs,
                Boolean estado,
                Timestamp fechaAceptado) {
}
