package com.mgj.servicio_social.dto.privacy;

import java.util.UUID;

public record ConsentimientoRequestDTO(
    UUID idPolitica,
    Boolean esMenor,
    String acudienteNombre
) {}
