package com.mgj.servicio_social.dto.postulacionDTO;

import java.util.UUID;

public record PostulacionRequestDTO(
        UUID idEstudiante,
        UUID idOfertaEntSs) {
}
