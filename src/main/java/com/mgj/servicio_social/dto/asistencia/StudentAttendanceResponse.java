package com.mgj.servicio_social.dto.asistencia;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.util.UUID;

public record StudentAttendanceResponse(
    UUID idEstudiante,
    String nombres,
    String apellidos,
    String identificacion,
    Boolean asistencia,
    String estadoValidation
) implements ModeloGenerico {}
