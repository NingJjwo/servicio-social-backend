package com.mgj.servicio_social.dto.asistencia;

import java.util.List;
import java.util.UUID;

public record AsistenciaBulkRequest(
    UUID idActividad,
    List<UUID> idEstudiantes,
    Boolean asistencia
) {}
