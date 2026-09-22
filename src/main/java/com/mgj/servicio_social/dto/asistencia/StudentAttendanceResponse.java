package com.mgj.servicio_social.dto.asistencia;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.PostulacionEstudiante;

import java.util.UUID;

public record StudentAttendanceResponse(
        UUID idEstudiante,
        String nombres,
        String apellidos,
        String identificacion,
        Boolean asistencia,
        String estadoValidation) implements ModeloGenerico {

    public static StudentAttendanceResponse from(PostulacionEstudiante p, ActividadEstudiante ae) {
        return new StudentAttendanceResponse(
                p.getEstudiante().getId(),
                p.getEstudiante().getNombres(),
                p.getEstudiante().getApellidos(),
                p.getEstudiante().getIdentificacion(),
                ae != null ? ae.getAsistencia() : false,
                ae != null ? "REGISTRADA" : "PENDIENTE");
    }
}
